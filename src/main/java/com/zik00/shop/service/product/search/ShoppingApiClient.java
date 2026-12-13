package com.zik00.shop.service.product.search;

import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiCredentials;
import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiProvider;
import com.zik00.shop.dto.product.search.ProductSearchItemResponse;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.w3c.dom.Element;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Official 11st/Bunjang search, plus explicit partner JSON contracts. Never uses private storefront endpoints. */
@Component
public class ShoppingApiClient {
    private static final int MAX_RESPONSE_BYTES = 2_000_000;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z][a-zA-Z0-9]*)}");
    private final RestClient http;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Consumer<URI> endpointValidator;
    private final Clock clock;

    public ShoppingApiClient() {
        this(RestClient.builder().requestFactory(requestFactory()), ShoppingApiClient::validatePublicEndpoint, Clock.systemUTC());
    }

    ShoppingApiClient(RestClient.Builder builder, Consumer<URI> endpointValidator, Clock clock) {
        this.http = builder.build(); this.endpointValidator = endpointValidator; this.clock = clock;
    }

    public void verify(ShoppingApiCredentials credentials) { search(credentials, "가방", 1, 1); }

    public void validateConfiguration(ShoppingApiCredentials credentials) {
        if (credentials.provider() == ShoppingApiProvider.BUNJANG) {
            if (!credentials.value("jwtAlgorithm").isBlank()
                    && !Set.of("HS256", "HS512").contains(credentials.value("jwtAlgorithm")))
                throw new IllegalArgumentException("JWT 서명 알고리즘은 HS256 또는 HS512로 입력해 주세요.");
        }
        if (!credentials.provider().connectionMode().equals("PARTNER_JSON")) return;
        for (String key : List.of("endpoint", "tokenEndpoint")) {
            if (!credentials.value(key).isBlank() && endpointSyntax(credentials.value(key)).getRawQuery() != null)
                throw new IllegalArgumentException("API 주소의 조회 항목은 암호화되는 조회 파라미터에 입력해 주세요.");
        }
        for (String key : List.of("headers", "queryParameters")) jsonMap(credentials.value(key));
        if (!credentials.value("requestBody").isBlank()) mapper.readValue(credentials.value("requestBody"), Object.class);
        if (!credentials.value("requestMethod").isBlank()
                && !Set.of("GET", "POST_JSON").contains(credentials.value("requestMethod")))
            throw new IllegalArgumentException("조회 요청 방식은 GET 또는 POST_JSON이어야 합니다.");
        if (!credentials.value("tokenAuthMethod").isBlank()
                && !Set.of("BODY", "BASIC").contains(credentials.value("tokenAuthMethod")))
            throw new IllegalArgumentException("OAuth 인증 방식은 BODY 또는 BASIC이어야 합니다.");
        for (String key : List.of("itemsPath", "idPath", "namePath", "pricePath", "urlPath", "imagePath", "totalPath", "successPath")) {
            String value = credentials.value(key);
            if (!value.isBlank() && !value.startsWith("/")) throw new IllegalArgumentException("응답 항목 경로는 /로 시작하는 JSON Pointer로 입력해 주세요.");
        }
        if (credentials.value("successPath").isBlank() != credentials.value("successValue").isBlank())
            throw new IllegalArgumentException("성공 코드 경로와 값을 함께 입력해 주세요.");
        if (!credentials.value("tokenEndpoint").isBlank()
                && (credentials.value("clientId").isBlank() || credentials.value("clientSecret").isBlank()))
            throw new IllegalArgumentException("OAuth 토큰 발급에는 Client ID와 Client Secret이 필요합니다.");
    }

    public SearchResult search(ShoppingApiCredentials credentials, String query, int page, int pageSize) {
        return search(credentials, query, page, pageSize, null);
    }

    public SearchResult search(ShoppingApiCredentials credentials, String query, int page, int pageSize, String cursor) {
        if (query == null || query.isBlank() || query.length() > 100 || page < 1 || pageSize < 1 || pageSize > 30)
            throw new IllegalArgumentException("검색어와 페이지 값을 확인해 주세요.");
        validateConfiguration(credentials);
        try {
            return switch (credentials.provider()) {
                case ELEVEN_ST -> elevenStreet(credentials, query, page, pageSize);
                case BUNJANG -> bunjang(credentials, query, page, pageSize, cursor);
                default -> partner(credentials, query, page, pageSize);
            };
        } catch (Exception exception) {
            // Do not retain upstream exceptions: URL/query/header/body may contain authentication secrets.
            throw new IllegalStateException(credentials.provider().label()
                    + " API 연결 또는 상품 응답 확인에 실패했습니다. 인증·조회 권한·요청 및 응답 명세를 확인해 주세요.");
        }
    }

    private SearchResult elevenStreet(ShoppingApiCredentials credentials, String query, int page, int size) throws Exception {
        URI uri = UriComponentsBuilder.fromUriString("https://openapi.11st.co.kr/openapi/OpenApiService.tmall")
                .queryParam("key", "{key}").queryParam("apiCode", "ProductSearch").queryParam("keyword", "{query}")
                .queryParam("pageNum", page).queryParam("pageSize", size)
                .encode().buildAndExpand(Map.of("key", credentials.value("apiKey"), "query", query)).toUri();
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Element root = factory.newDocumentBuilder().parse(new ByteArrayInputStream(request(uri, Map.of(), null))).getDocumentElement();
        if (!root.getTagName().equals("ProductSearchResponse") || root.getElementsByTagName("Products").getLength() == 0)
            throw new IllegalStateException();
        var items = new ArrayList<ProductSearchItemResponse>();
        var products = root.getElementsByTagName("Product");
        for (int i = 0; i < products.getLength(); i++) {
            Element product = (Element) products.item(i);
            String price = xml(product, "SalePrice");
            if (price.isBlank()) price = xml(product, "ProductPrice");
            items.add(item(credentials.provider(), xml(product, "ProductCode"), xml(product, "ProductName"), price,
                    first(xml(product, "DetailPageUrl"), xml(product, "ProductDetailUrl")),
                    first(xml(product, "ProductImage"), xml(product, "ImageUrl"))));
        }
        String total = xml(root, "TotalCount");
        return new SearchResult(total.isBlank() ? items.size() : Long.parseLong(total), List.copyOf(items), null);
    }

    private SearchResult bunjang(ShoppingApiCredentials credentials, String query, int page, int size, String cursor) throws Exception {
        if (page != 1 && (cursor == null || cursor.isBlank())) throw new IllegalArgumentException("번개장터 다음 페이지는 cursor로 조회해야 합니다.");
        var builder = UriComponentsBuilder.fromUriString("https://openapi.bunjang.co.kr/api/v1/products")
                .queryParam("q", "{query}").queryParam("size", size);
        Map<String,String> parameters = new LinkedHashMap<>(); parameters.put("query", query);
        if (cursor != null && !cursor.isBlank()) { builder.queryParam("cursor", "{cursor}"); parameters.put("cursor", cursor); }
        URI uri = builder.encode().buildAndExpand(parameters).toUri();
        JsonNode root = mapper.readTree(request(uri, Map.of("Authorization", "Bearer " + bunjangToken(credentials)), null));
        if (!root.path("data").isArray()) throw new IllegalStateException();
        List<ProductSearchItemResponse> items = new ArrayList<>();
        for (JsonNode product : root.path("data")) {
            if (!product.path("saleStatus").asString().equals("SELLING")) continue;
            String id = product.path("pid").asString();
            items.add(item(credentials.provider(), id, product.path("name").asString(), product.path("price").asString(),
                    "https://m.bunjang.co.kr/products/" + id,
                    product.path("imageUrlTemplate").asString().replace("{cnt}", "1")));
        }
        String nextCursor = root.path("hasNext").asBoolean() ? root.path("nextCursor").asString() : null;
        return new SearchResult(items.size(), List.copyOf(items), nextCursor);
    }

    String bunjangToken(ShoppingApiCredentials credentials) throws Exception {
        String algorithm = credentials.value("jwtAlgorithm");
        String macName = switch (algorithm) { case "HS256" -> "HmacSHA256"; case "HS512" -> "HmacSHA512"; default -> throw new IllegalArgumentException(); };
        var encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString(mapper.writeValueAsBytes(Map.of("alg", algorithm, "typ", "JWT")));
        String claims = encoder.encodeToString(mapper.writeValueAsBytes(Map.of("accessKey", credentials.value("accessKey"), "iat", clock.instant().getEpochSecond())));
        String value = header + "." + claims;
        Mac mac = Mac.getInstance(macName);
        mac.init(new SecretKeySpec(credentials.value("secretKey").getBytes(StandardCharsets.UTF_8), macName));
        return value + "." + encoder.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.US_ASCII)));
    }

    private SearchResult partner(ShoppingApiCredentials credentials, String query, int page, int size) {
        Map<String, String> variables = new LinkedHashMap<>(credentials.fields());
        variables.put("query", query); variables.put("page", String.valueOf(page)); variables.put("pageSize", String.valueOf(size));
        if (!credentials.value("tokenEndpoint").isBlank()) variables.put("accessToken", oauthToken(credentials));
        Map<String, Object> parameters = jsonMap(credentials.value("queryParameters"));
        var builder = UriComponentsBuilder.fromUri(endpointSyntax(credentials.value("endpoint")));
        Map<String, Object> uriVariables = new LinkedHashMap<>();
        parameters.forEach((key, value) -> { String name = "p" + uriVariables.size(); builder.queryParam(key, "{" + name + "}"); uriVariables.put(name, expand(String.valueOf(value), variables)); });
        URI uri = builder.encode().buildAndExpand(uriVariables).toUri();
        Map<String, String> headers = new LinkedHashMap<>();
        jsonMap(credentials.value("headers")).forEach((key, value) -> headers.put(key, expand(String.valueOf(value), variables)));
        if (headers.keySet().stream().noneMatch(key -> key.equalsIgnoreCase("Authorization")) && !variables.getOrDefault("accessToken", "").isBlank())
            headers.put("Authorization", "Bearer " + variables.get("accessToken"));
        Object body = credentials.value("requestMethod").equals("POST_JSON")
                ? expandJson(mapper.readValue(first(credentials.value("requestBody"), "{}"), Object.class), variables) : null;
        JsonNode root = mapper.readTree(request(uri, headers, body));
        if (!credentials.value("successPath").isBlank()
                && !at(root, credentials.value("successPath")).asString().equals(credentials.value("successValue")))
            throw new IllegalStateException();
        JsonNode products = at(root, credentials.value("itemsPath"));
        if (!products.isArray()) throw new IllegalStateException();
        List<ProductSearchItemResponse> items = new ArrayList<>();
        for (JsonNode product : products) items.add(item(credentials.provider(),
                at(product, credentials.value("idPath")).asString(), at(product, credentials.value("namePath")).asString(),
                at(product, credentials.value("pricePath")).asString(), at(product, credentials.value("urlPath")).asString(),
                credentials.value("imagePath").isBlank() ? "" : at(product, credentials.value("imagePath")).asString()));
        long total = credentials.value("totalPath").isBlank() ? items.size() : at(root, credentials.value("totalPath")).asLong();
        return new SearchResult(total, List.copyOf(items), null);
    }

    private String oauthToken(ShoppingApiCredentials credentials) {
        URI uri = endpointSyntax(credentials.value("tokenEndpoint")); endpointValidator.accept(uri);
        var form = new org.springframework.util.LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        if (!credentials.value("scope").isBlank()) form.add("scope", credentials.value("scope"));
        var spec = http.post().uri(uri).contentType(MediaType.APPLICATION_FORM_URLENCODED);
        if (credentials.value("tokenAuthMethod").equals("BASIC")) spec.headers(headers -> headers.setBasicAuth(credentials.value("clientId"), credentials.value("clientSecret")));
        else { form.add("client_id", credentials.value("clientId")); form.add("client_secret", credentials.value("clientSecret")); }
        byte[] responseBytes = spec.body(form).exchange((req, res) -> readResponse(res));
        JsonNode response = mapper.readTree(responseBytes);
        String token = response.path("access_token").asString();
        if (token.isBlank()) throw new IllegalStateException();
        return token;
    }

    private byte[] request(URI uri, Map<String, String> headers, Object body) {
        endpointValidator.accept(uri);
        var spec = http.method(body == null ? HttpMethod.GET : HttpMethod.POST).uri(uri).accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML);
        headers.forEach((key, value) -> {
            if (!key.matches("[A-Za-z0-9_-]+") || Set.of("host", "content-length", "connection", "cookie").contains(key.toLowerCase(Locale.ROOT)) || value.contains("\r") || value.contains("\n")) throw new IllegalArgumentException();
            spec.header(key, value);
        });
        if (body != null) spec.contentType(MediaType.APPLICATION_JSON).body(body);
        return spec.exchange((req, res) -> readResponse(res));
    }

    private byte[] readResponse(org.springframework.http.client.ClientHttpResponse response) throws java.io.IOException {
        if (!response.getStatusCode().is2xxSuccessful()) throw new IllegalStateException();
        byte[] result = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
        if (result.length > MAX_RESPONSE_BYTES) throw new IllegalStateException();
        return result;
    }

    private ProductSearchItemResponse item(ShoppingApiProvider provider, String id, String name, String price, String url, String image) {
        long amount = new BigDecimal(price.replace(",", "").strip()).longValueExact();
        String cleanName = org.jsoup.Jsoup.parse(name).text();
        URI source = URI.create(url);
        if (id.isBlank() || cleanName.isBlank() || amount <= 0 || source.getHost() == null || source.getUserInfo() != null
                || !Set.of("http", "https").contains(source.getScheme())) throw new IllegalStateException();
        String productId = "API-" + provider.name() + "-" + Base64.getUrlEncoder().withoutPadding().encodeToString(id.getBytes(StandardCharsets.UTF_8));
        return new ProductSearchItemResponse(productId, provider.name(), provider.label(), cleanName, "상품", "", amount, null, "KRW", image, url, null);
    }

    static URI endpointSyntax(String value) {
        URI uri = URI.create(value);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null
                || uri.getPort() != -1 && uri.getPort() != 443) throw new IllegalArgumentException("API 주소는 인증 정보 없는 HTTPS 주소여야 합니다.");
        return uri;
    }

    static void validatePublicEndpoint(URI uri) {
        endpointSyntax(uri.toString());
        try {
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                byte[] bytes = address.getAddress(); int first = bytes[0] & 255;
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress()) throw new IllegalArgumentException();
                if (bytes.length == 4 && (first == 0 || first >= 224 || first == 100 && (bytes[1] & 255) >= 64 && (bytes[1] & 255) <= 127
                        || first == 198 && ((bytes[1] & 255) == 18 || (bytes[1] & 255) == 19))) throw new IllegalArgumentException();
                if (bytes.length == 16 && ((first & 224) != 32 || first == 32 && bytes[1] == 2
                        || first == 32 && bytes[1] == 1 && bytes[2] == 0 && bytes[3] == 0)) throw new IllegalArgumentException();
            }
        } catch (Exception exception) { throw new IllegalArgumentException("공개 인터넷의 API 주소만 연결할 수 있습니다."); }
    }

    private Map<String, Object> jsonMap(String value) {
        if (value.isBlank()) return Map.of();
        Object parsed = mapper.readValue(value, Object.class);
        if (!(parsed instanceof Map<?, ?> map)) throw new IllegalArgumentException("요청 항목은 JSON 객체로 입력해 주세요.");
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, item) -> result.put(String.valueOf(key), item)); return result;
    }
    private String expand(String value, Map<String, String> variables) {
        return PLACEHOLDER.matcher(value).replaceAll(match -> {
            String replacement = variables.get(match.group(1));
            if (replacement == null || replacement.isBlank()) throw new IllegalArgumentException();
            return java.util.regex.Matcher.quoteReplacement(replacement);
        });
    }
    private Object expandJson(Object value, Map<String, String> variables) {
        if (value instanceof String text) return expand(text, variables);
        if (value instanceof List<?> list) return list.stream().map(item -> expandJson(item, variables)).toList();
        if (value instanceof Map<?, ?> map) { var result = new LinkedHashMap<String, Object>(); map.forEach((key, item) -> result.put(String.valueOf(key), expandJson(item, variables))); return result; }
        return value;
    }
    private JsonNode at(JsonNode root, String pointer) { return pointer.equals("/") ? root : root.at(pointer); }
    private String xml(Element element, String tag) { var nodes = element.getElementsByTagName(tag); return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().strip(); }
    private static String first(String value, String fallback) { return value.isBlank() ? fallback : value; }
    private static JdkClientHttpRequestFactory requestFactory() {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(Duration.ofSeconds(8)); return factory;
    }
    public record SearchResult(long totalCount, List<ProductSearchItemResponse> items, String nextCursor) { }
}
