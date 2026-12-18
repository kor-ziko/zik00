package com.zik00.shop.service.integrations;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class InternationalServicesTest {
 private final ConnectedServiceSettings connected=mock(ConnectedServiceSettings.class);
 private final IntegrationProperties properties=mock(IntegrationProperties.class);
 private final ProviderHttpClient http=mock(ProviderHttpClient.class);
 private final CountryServicePolicy policies=mock(CountryServicePolicy.class);
 private final ObjectMapper mapper=new ObjectMapper();
 private CountryServicePolicy.Profile profile(String provider,boolean enabled){return new CountryServicePolicy.Profile("US",provider,Map.of("usps","usps"),"","","",enabled,1);}
 private InternationalTaxEstimate.Request request(){return new InternationalTaxEstimate.Request("KR","US","USD",new BigDecimal("10"),BigDecimal.ZERO,List.of(new InternationalTaxEstimate.Item("61091000","VN",new BigDecimal("100"))));}
 @Test void taxUsesActualOriginHsDestinationAndCurrencyWithoutChangingCheckout(){
  when(policies.get("US")).thenReturn(profile("NONE",true));when(connected.get("easyshipKey")).thenReturn("TEST_TOKEN");when(connected.get("easyshipUrl")).thenReturn("https://public-api.easyship.com/2024-09/taxes_and_duties");
  when(http.call(anyString(),anyMap(),any(),anyInt())).thenAnswer(call->{Map<?,?> body=call.getArgument(2);assertThat(body.get("destination_country_alpha2")).isEqualTo("US");assertThat(body.get("origin_country_alpha2")).isEqualTo("KR");assertThat(((List<Map<?,?>>)body.get("items")).getFirst().get("duty_origin_country_alpha2")).isEqualTo("VN");return "{\"tax_and_duty\":{\"currency\":\"USD\",\"tax\":20,\"duty\":5}}";});
  var result=new InternationalTaxEstimate(connected,properties,http,policies,mapper).estimate(request());assertThat(result.status()).isEqualTo("ESTIMATED");assertThat(result.tax()).isEqualByComparingTo("20");assertThat(result.duty()).isEqualByComparingTo("5");assertThat(result.estimated()).isTrue();
 }
 @Test void missingPermissionAndUnknownTaxNeverBecomeZeroTax(){
  when(policies.get("US")).thenReturn(profile("NONE",false));var tax=new InternationalTaxEstimate(connected,properties,http,policies,mapper);assertThat(tax.estimate(request()).status()).isEqualTo("NOT_ENABLED");verifyNoInteractions(http);
  when(policies.get("US")).thenReturn(profile("NONE",true));when(connected.get("easyshipKey")).thenReturn("");assertThat(tax.estimate(request()).tax()).isNull();verifyNoInteractions(http);
  when(connected.get("easyshipKey")).thenReturn("TEST");when(connected.get("easyshipUrl")).thenReturn("https://public-api.easyship.com/2024-09/taxes_and_duties");when(http.call(anyString(),anyMap(),any(),anyInt())).thenReturn("{\"tax_and_duty\":{\"currency\":\"USD\"}}");assertThat(tax.estimate(request()).tax()).isNull();
 }
 @Test void invalidItemAndCurrencyAreRejectedBeforeAnyExternalCall(){
  var tax=new InternationalTaxEstimate(connected,properties,http,policies,mapper);assertThatThrownBy(()->tax.estimate(new InternationalTaxEstimate.Request("KR","US","INVALID",BigDecimal.ZERO,BigDecimal.ZERO,request().items()))).isInstanceOf(IllegalArgumentException.class);
  assertThatThrownBy(()->tax.estimate(new InternationalTaxEstimate.Request("KR","US","USD",BigDecimal.ZERO,BigDecimal.ZERO,List.of(new InternationalTaxEstimate.Item("123456","KR",BigDecimal.TEN))))).isInstanceOf(IllegalArgumentException.class);verifyNoInteractions(http);
 }
 @Test void aftershipUsesShipmentCountryAndExactRegisteredCarrierAndCachesReadOnlyResult(){
  when(policies.get("US")).thenReturn(profile("AFTERSHIP",false));when(connected.get("aftershipKey")).thenReturn("TEST");when(connected.get("aftershipUrl")).thenReturn("https://api.aftership.com/tracking/2026-07/trackings");when(properties.getRevision()).thenReturn("test");
  when(http.call(anyString(),anyMap(),isNull(),anyInt())).thenReturn("{\"data\":{\"trackings\":[{\"tracking_number\":\"OTHER\",\"slug\":\"usps\",\"tag\":\"Delivered\"},{\"tracking_number\":\"ABC123\",\"slug\":\"usps\",\"tag\":\"InTransit\",\"checkpoints\":[{\"tag\":\"InTransit\",\"checkpoint_time\":\"2026-12-17T10:00:00Z\",\"message\":\"Moving\"}]}]}}");
  var tracking=new DeliveryTrackingGateway(properties,http,mapper);ReflectionTestUtils.setField(tracking,"countries",policies);ReflectionTestUtils.setField(tracking,"connected",connected);var result=tracking.track("usps","ABC-123","US");assertThat(result.source()).isEqualTo("AFTERSHIP");assertThat(result.status()).isEqualTo("IN_TRANSIT");assertThat(result.events()).hasSize(1);tracking.track("usps","ABC-123","US");verify(http,times(1)).call(contains("tracking_numbers=ABC123&slug=usps"),anyMap(),isNull(),anyInt());
 }
 @Test void unregisteredTrackingIsNotCreatedAndNoCourierIsGuessed(){
  when(policies.get("US")).thenReturn(profile("AFTERSHIP",false));when(connected.get("aftershipKey")).thenReturn("TEST");when(connected.get("aftershipUrl")).thenReturn("https://api.aftership.com/tracking/2026-07/trackings");when(properties.getRevision()).thenReturn("x");when(http.call(anyString(),anyMap(),isNull(),anyInt())).thenReturn("{\"data\":{\"trackings\":[]}}");var tracking=new DeliveryTrackingGateway(properties,http,mapper);ReflectionTestUtils.setField(tracking,"countries",policies);ReflectionTestUtils.setField(tracking,"connected",connected);assertThat(tracking.track("unmapped","ABC","US").status()).isEqualTo("UNSUPPORTED_CARRIER");assertThat(tracking.track("usps","ABC","US").status()).isEqualTo("TRACKING_NOT_REGISTERED");verify(http,never()).call(anyString(),anyMap(),notNull(),anyInt());
 }
 @Test void deliveryTrackerAlsoUsesVerifiedCountryCarrierMappings(){
  when(policies.get("US")).thenReturn(new CountryServicePolicy.Profile("US","DELIVERY_TRACKER",Map.of("USPS","us.usps"),"","","",false,1));when(properties.trackingConfigured()).thenReturn(true);when(properties.getRevision()).thenReturn("test");when(properties.getTrackerUrl()).thenReturn("https://apis.tracker.delivery/graphql");when(http.call(anyString(),anyMap(),any(),anyInt())).thenAnswer(call->{Map<?,?> body=call.getArgument(2);assertThat(((Map<?,?>)body.get("variables")).get("carrier")).isEqualTo("us.usps");return "{\"data\":{\"track\":{\"lastEvent\":{\"status\":{\"code\":\"DELIVERED\"}},\"events\":{\"edges\":[]}}}}";});var tracking=new DeliveryTrackingGateway(properties,http,mapper);ReflectionTestUtils.setField(tracking,"countries",policies);assertThat(tracking.track("USPS","ABC","US").status()).isEqualTo("DELIVERED");assertThat(tracking.track(null,"ABC","US").status()).isEqualTo("UNSUPPORTED_CARRIER");
 }
}
