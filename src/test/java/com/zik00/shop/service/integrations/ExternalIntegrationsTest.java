package com.zik00.shop.service.integrations;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import org.mockito.ArgumentCaptor;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExternalIntegrationsTest {
 final IntegrationProperties settings=new IntegrationProperties();final ProviderHttpClient http=mock(ProviderHttpClient.class);final ObjectMapper mapper=new ObjectMapper();
 @Test void noKeysMeansNoOutboundRequests(){var ai=new AiProductAnalysis(settings,http,mapper);assertThat(ai.analyze("白いバッグ",null).mode()).isEqualTo("LOCAL");assertThat(new LiveProductSearch(settings,http,mapper).search("가방","KR").status()).isEqualTo("NOT_CONFIGURED");assertThat(new DeliveryTrackingGateway(settings,http,mapper).track("CJ","1234").status()).isEqualTo("NOT_CONFIGURED");verifyNoInteractions(http);}
 @Test void aiUsesStructuredOutputAndNeverStoresImageOrOffersPurchaseTools(){
  settings.setOpenaiKey("TEST_KEY");var intent=new AiProductAnalysis.Intent("화이트 가방","Brand","Model","white","bag","visible",5000L,.8);String response=mapper.writeValueAsString(Map.of("status","completed","output",List.of(Map.of("content",List.of(Map.of("type","output_text","text",mapper.writeValueAsString(intent)))))));
  when(http.call(anyString(),anyMap(),any(),anyInt())).thenReturn(response);var result=new AiProductAnalysis(settings,http,mapper).analyze("白いバッグ",new byte[]{1,2});assertThat(result.intent().koreanQuery()).isEqualTo("화이트 가방");assertThat(result.mode()).isEqualTo("OPENAI");
  var body=ArgumentCaptor.forClass(Object.class);verify(http).call(eq("https://api.openai.com/v1/responses"),eq(Map.of("Authorization","Bearer TEST_KEY")),body.capture(),anyInt());var map=(Map<?,?>)body.getValue();assertThat(map.get("store")).isEqualTo(false);assertThat(map.containsKey("tools")).isFalse();assertThat(map.toString()).contains("json_schema","input_image");
 }
 @Test void aiRefusalAndInvalidBudgetsSafelyFallBack(){settings.setOpenaiKey("TEST_KEY");when(http.call(anyString(),anyMap(),any(),anyInt())).thenReturn("{\"status\":\"incomplete\"}");assertThat(new AiProductAnalysis(settings,http,mapper).analyze("가방",null).mode()).isEqualTo("LOCAL_FALLBACK");assertThatThrownBy(()->AiProductAnalysis.validate(new AiProductAnalysis.Intent("가방","","","","","",-1L,.8))).isInstanceOf(IllegalArgumentException.class);}
 @Test void apiFailureDoesNotExposeCredentials(){settings.setOpenaiKey("SECRET");when(http.call(anyString(),anyMap(),any(),anyInt())).thenThrow(new RuntimeException("SECRET"));var result=new AiProductAnalysis(settings,http,mapper).analyze("가방",null);assertThat(result.notice()).doesNotContain("SECRET");assertThat(result.intent()).isNull();}
 @Test void braveOnlyReturnsSupportedShopsAndNeverInventsPrices(){settings.setBraveKey("TEST_KEY");when(http.call(anyString(),anyMap(),isNull(),anyInt())).thenReturn("{\"web\":{\"results\":[{\"title\":\"<b>Bag</b>\",\"url\":\"https://www.musinsa.com/products/1\"},{\"title\":\"BAD\",\"url\":\"https://musinsa.com.evil.test/a\"},{\"url\":\"http://127.0.0.1/admin\"}]}}");var result=new LiveProductSearch(settings,http,mapper).search("화이트 가방","KR");assertThat(result.status()).isEqualTo("LIVE");assertThat(result.offers()).hasSize(1);assertThat(result.offers().getFirst().name()).isEqualTo("Bag");assertThat(result.offers().getFirst().price()).isNull();}
 @Test void japaneseReferenceDoesNotTriggerExternalSearch(){settings.setBraveKey("TEST");var result=new LiveProductSearch(settings,http,mapper).search("バッグ","JP");assertThat(result.status()).isEqualTo("REFERENCE_ONLY");assertThat(result.offers()).isEmpty();verifyNoInteractions(http);}
 @Test void trackingReturnsOnlyEventDataAndCachesSuccessfulResponses(){settings.setTrackerClientId("ID");settings.setTrackerClientSecret("SECRET");when(http.call(anyString(),anyMap(),any(),anyInt())).thenReturn("{\"data\":{\"track\":{\"lastEvent\":{\"status\":{\"code\":\"IN_TRANSIT\"}},\"events\":{\"edges\":[{\"node\":{\"time\":\"2026-12-15T01:00:00Z\",\"status\":{\"code\":\"IN_TRANSIT\",\"name\":\"이동중\"},\"location\":{\"name\":\"허브\"},\"description\":\"출발\"}}]},\"recipient\":{\"name\":\"PRIVATE\"}}}}");var gateway=new DeliveryTrackingGateway(settings,http,mapper);var result=gateway.track("CJ","12-34");assertThat(result.events()).hasSize(1);assertThat(mapper.writeValueAsString(result)).doesNotContain("PRIVATE","SECRET");gateway.track("CJ","1234");verify(http,times(1)).call(anyString(),anyMap(),any(),anyInt());}
 @Test void graphqlErrorsNeverBecomeSuccessfulTracking(){settings.setTrackerClientId("ID");settings.setTrackerClientSecret("SECRET");when(http.call(anyString(),anyMap(),any(),anyInt())).thenReturn("{\"errors\":[{\"message\":\"unauthenticated SECRET\"}]}");var result=new DeliveryTrackingGateway(settings,http,mapper).track("EMS","EE123");assertThat(result.status()).isEqualTo("UNAVAILABLE");assertThat(result.message()).doesNotContain("SECRET");}
 @Test void lineSupportRejectsSpoofedHostsAndJavascript(){settings.setLineSupportUrl("https://line.me.evil.test/R/ti/p/a");assertThat(settings.supportUrl()).isEmpty();settings.setLineSupportUrl("javascript:alert(1)");assertThat(settings.supportUrl()).isEmpty();settings.setLineSupportUrl("https://lin.ee/Ab123");assertThat(settings.supportUrl()).isEqualTo("https://lin.ee/Ab123");}
 @Test void searchFailuresAreDistinguishableWithoutLeakingCredentials(){
  settings.setBraveKey("SECRET");
  for(var pair:Map.of("PROVIDER_HTTP_401","UNAUTHORIZED","PROVIDER_HTTP_403","UNAUTHORIZED","PROVIDER_HTTP_429","RATE_LIMITED","DAILY_LIMIT","DAILY_LIMIT","PROVIDER_HTTP_500","UNAVAILABLE").entrySet()){
   doThrow(new ProviderHttpClient.Unavailable(pair.getKey())).when(http).call(anyString(),anyMap(),isNull(),anyInt());
   var found=new LiveProductSearch(settings,http,mapper).search("가방","KR");assertThat(found.status()).isEqualTo(pair.getValue());assertThat(found.offers()).isEmpty();assertThat(mapper.writeValueAsString(found)).doesNotContain("SECRET");
  }
 }
}
