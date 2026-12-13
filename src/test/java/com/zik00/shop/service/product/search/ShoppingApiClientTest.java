package com.zik00.shop.service.product.search;

import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiCredentials;
import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiProvider;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ShoppingApiClientTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-13T00:00:00Z"), ZoneOffset.UTC);
    private final ShoppingApiClient client = new ShoppingApiClient(builder, uri -> {}, clock);
    private final ObjectMapper mapper = new ObjectMapper();

    @Test void elevenStreetUsesTheApprovedKeyAndParsesKoreanXml() {
        server.expect(request -> {
            assertThat(request.getURI().getHost()).isEqualTo("openapi.11st.co.kr");
            assertThat(request.getURI().getQuery()).contains("apiCode=ProductSearch", "key=test-key", "pageNum=1");
            assertThat(request.getURI().getRawQuery()).contains("%26");
        }).andRespond(withSuccess(("<?xml version=\"1.0\" encoding=\"EUC-KR\"?><ProductSearchResponse><Products><TotalCount>1</TotalCount>"
                + "<Product><ProductCode>123</ProductCode><ProductName>한국 상품</ProductName><SalePrice>12000</SalePrice>"
                + "<DetailPageUrl>https://www.11st.co.kr/products/123</DetailPageUrl><ProductImage>https://image.11st.co.kr/123.jpg</ProductImage>"
                + "</Product></Products></ProductSearchResponse>").getBytes(Charset.forName("EUC-KR")), MediaType.APPLICATION_XML));
        var result = client.search(new ShoppingApiCredentials(ShoppingApiProvider.ELEVEN_ST, Map.of("apiKey", "test-key")), "가방 & 신발", 1, 10);
        assertThat(result.totalCount()).isEqualTo(1);
        assertThat(result.items().getFirst().name()).isEqualTo("한국 상품");
        assertThat(result.items().getFirst().price()).isEqualTo(12000);
        assertThat(result.items().getFirst().currency()).isEqualTo("KRW");
        server.verify();
    }

    @Test void elevenStreetErrorAndHtmlLoginResponsesCannotPassVerification() {
        server.expect(request -> {}).andRespond(withSuccess("<ErrorResponse><Message>secret=test-key</Message></ErrorResponse>", MediaType.APPLICATION_XML));
        assertThatThrownBy(() -> client.verify(new ShoppingApiCredentials(ShoppingApiProvider.ELEVEN_ST, Map.of("apiKey", "test-key"))))
                .isInstanceOf(IllegalStateException.class).hasMessageNotContaining("test-key").hasNoCause();
    }

    @Test void bunjangSignsFreshJwtAndPassesTheCursorWithoutUsingOffsetPages() throws Exception {
        var credentials = new ShoppingApiCredentials(ShoppingApiProvider.BUNJANG,
                Map.of("accessKey", "test-access", "secretKey", "test-secret", "jwtAlgorithm", "HS512"));
        server.expect(request -> {
            assertThat(request.getURI().getPath()).isEqualTo("/api/v1/products");
            assertThat(request.getURI().getRawQuery()).contains("cursor=%5B1%2C2%5D");
            String[] token = request.getHeaders().getFirst("Authorization").substring(7).split("\\.");
            var decoder = Base64.getUrlDecoder();
            assertThat(mapper.readTree(decoder.decode(token[0])).path("alg").asString()).isEqualTo("HS512");
            var claims = mapper.readTree(decoder.decode(token[1]));
            assertThat(claims.path("accessKey").asString()).isEqualTo("test-access");
            assertThat(claims.path("iat").asLong()).isEqualTo(clock.instant().getEpochSecond());
            try {
                Mac mac = Mac.getInstance("HmacSHA512");
                mac.init(new SecretKeySpec("test-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
                assertThat(decoder.decode(token[2])).isEqualTo(mac.doFinal((token[0]+"."+token[1]).getBytes(StandardCharsets.US_ASCII)));
            } catch (Exception exception) { throw new AssertionError(exception); }
        }).andRespond(withSuccess("{\"data\":[{\"pid\":1,\"name\":\"상품\",\"price\":13000,\"saleStatus\":\"SELLING\",\"imageUrlTemplate\":\"https://media.bunjang.co.kr/1_{cnt}.jpg\"}],\"hasNext\":true,\"nextCursor\":\"next\"}", MediaType.APPLICATION_JSON));
        var result = client.search(credentials, "상품", 1, 10, "[1,2]");
        assertThat(result.items().getFirst().imageUrl()).endsWith("1_1.jpg");
        assertThat(result.nextCursor()).isEqualTo("next");
        server.verify();
    }

    @Test void registeredPartnerContractExpandsCredentialsAndMapsProducts() {
        var fields = partnerFields();
        fields.put("apiKey", "partner-secret");
        fields.put("headers", "{\"X-API-Key\":\"{apiKey}\"}");
        fields.put("queryParameters", "{\"keyword\":\"{query}\",\"page\":\"{page}\"}");
        server.expect(request -> {
            assertThat(request.getHeaders().getFirst("X-API-Key")).isEqualTo("partner-secret");
            assertThat(request.getURI().getRawQuery()).contains("%26");
        }).andRespond(withSuccess("{\"data\":{\"items\":[{\"id\":\"p1\",\"name\":\"<b>제품</b>\",\"price\":\"15,000\",\"url\":\"https://www.ssg.com/item/1\"}]}}", MediaType.APPLICATION_JSON));
        var result = client.search(new ShoppingApiCredentials(ShoppingApiProvider.SSG, fields), "가방 &page=9", 1, 10);
        assertThat(result.items().getFirst().name()).isEqualTo("제품");
        assertThat(result.items().getFirst().price()).isEqualTo(15000);
        assertThat(result.items().getFirst().currency()).isEqualTo("KRW");
        server.verify();
    }

    @Test void oauthCredentialsAreExchangedBeforeThePartnerProductRequest() {
        var fields = partnerFields();
        fields.putAll(Map.of("tokenEndpoint", "https://partner.example/oauth/token", "clientId", "client", "clientSecret", "secret"));
        server.expect(request -> assertThat(request.getURI().getPath()).isEqualTo("/oauth/token"))
                .andRespond(withSuccess("{\"access_token\":\"fresh-token\"}", MediaType.APPLICATION_JSON));
        server.expect(request -> assertThat(request.getHeaders().getFirst("Authorization")).isEqualTo("Bearer fresh-token"))
                .andRespond(withSuccess("{\"data\":{\"items\":[]}}", MediaType.APPLICATION_JSON));
        assertThat(client.search(new ShoppingApiCredentials(ShoppingApiProvider.LOTTE_ON, fields), "상품", 1, 10).items()).isEmpty();
        server.verify();
    }

    @Test void nestedPostBodySubstitutionPreservesQuotesAndCannotInjectJson() {
        var fields = partnerFields();
        fields.put("requestMethod", "POST_JSON");
        fields.put("requestBody", "{\"filter\":{\"keyword\":\"{query}\"}}");
        server.expect(org.springframework.test.web.client.match.MockRestRequestMatchers.content()
                        .json("{\"filter\":{\"keyword\":\"a\\\",\\\"admin\\\":true\"}}"))
                .andRespond(withSuccess("{\"data\":{\"items\":[]}}", MediaType.APPLICATION_JSON));
        client.search(new ShoppingApiCredentials(ShoppingApiProvider.KREAM, fields), "a\",\"admin\":true", 1, 10);
        server.verify();
    }

    @Test void upstreamErrorsAndWrongResponseMappingsNeverReportAWorkingConnection() {
        server.expect(request -> {}).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("private-secret"));
        assertThatThrownBy(() -> client.search(new ShoppingApiCredentials(ShoppingApiProvider.SSG, partnerFields()), "상품", 1, 10))
                .hasMessageNotContaining("private-secret").hasNoCause();
        server.reset();
        server.expect(request -> {}).andRespond(withSuccess("{\"error\":\"expired\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.verify(new ShoppingApiCredentials(ShoppingApiProvider.SSG, partnerFields())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test void privateNetworkAndCredentialBearingEndpointsAreRejected() {
        for (String endpoint : List.of("https://127.0.0.1/api", "https://169.254.169.254/api", "https://[::1]/api"))
            assertThatThrownBy(() -> ShoppingApiClient.validatePublicEndpoint(URI.create(endpoint))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ShoppingApiClient.endpointSyntax("https://user:secret@partner.example/api")).isInstanceOf(IllegalArgumentException.class);
        var fields = partnerFields(); fields.put("endpoint", "https://partner.example/api?key=secret");
        assertThatThrownBy(() -> client.validateConfiguration(new ShoppingApiCredentials(ShoppingApiProvider.SSG, fields))).isInstanceOf(IllegalArgumentException.class);
    }

    private Map<String,String> partnerFields() {
        return new LinkedHashMap<>(Map.of("endpoint", "https://partner.example/products", "itemsPath", "/data/items",
                "idPath", "/id", "namePath", "/name", "pricePath", "/price", "urlPath", "/url"));
    }
}
