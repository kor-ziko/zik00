package com.zik00.shop.service.integrations;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.assertj.core.api.Assertions.*;
class ProviderHttpClientTest {
 @Test void rejectsArbitraryHostsBeforeSendingCredentials(){var http=new ProviderHttpClient();assertThatThrownBy(()->http.call("https://api.openai.com.evil.test/v1/responses",Map.of("Authorization","SECRET"),Map.of(),1)).hasMessage("INVALID_PROVIDER");}
 @Test void dailyCapStopsFurtherOutboundRequests(){var builder=RestClient.builder();var mock=MockRestServiceServer.bindTo(builder).build();mock.expect(requestTo("https://api.openai.com/v1/responses")).andRespond(withSuccess("{}",MediaType.APPLICATION_JSON));var http=new ProviderHttpClient(builder.build());assertThat(http.call("https://api.openai.com/v1/responses",Map.of(),Map.of(),1)).isEqualTo("{}");assertThatThrownBy(()->http.call("https://api.openai.com/v1/responses",Map.of(),Map.of(),1)).hasMessage("DAILY_LIMIT");mock.verify();}
 @Test void providerErrorsDoNotLeakUpstreamBodies(){var builder=RestClient.builder();var mock=MockRestServiceServer.bindTo(builder).build();mock.expect(anything()).andRespond(withStatus(org.springframework.http.HttpStatus.UNAUTHORIZED).body("SECRET-CREDENTIAL"));var http=new ProviderHttpClient(builder.build());assertThatThrownBy(()->http.call("https://api.openai.com/v1/responses",Map.of(),Map.of(),1)).hasMessage("PROVIDER_HTTP_401");}
}
