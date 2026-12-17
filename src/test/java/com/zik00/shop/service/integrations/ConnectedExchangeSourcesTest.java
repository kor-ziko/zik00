package com.zik00.shop.service.integrations;
import com.zik00.shop.service.product.pricing.DailyDisplayExchangeRateService;
import com.zik00.shop.service.security.SafeWebReader;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class ConnectedExchangeSourcesTest {
 @Test void changingTheSourceRefreshesTheCachedExchangeRates(){
  var settings=mock(ConnectedServiceSettings.class);var reader=mock(SafeWebReader.class);var selected=new AtomicReference<>("https://first.example.test/rates.xml");when(settings.value(eq("ecbUrl"),anyString())).thenAnswer(call->selected.get());String xml="<Envelope><Cube><Cube time='"+LocalDate.now()+"'><Cube currency='JPY' rate='160'/><Cube currency='KRW' rate='1600'/></Cube></Cube></Envelope>";when(reader.read(anyString(),anyInt(),anyString())).thenReturn(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8));var service=new DailyDisplayExchangeRateService("https://original.example.test/rates.xml");ReflectionTestUtils.setField(service,"connected",settings);ReflectionTestUtils.setField(service,"safeReader",reader);assertThat(service.ratesFor("JPY").targetCurrency()).isEqualTo("JPY");selected.set("https://second.example.test/rates.xml");service.ratesFor("JPY");verify(reader).read(eq("https://first.example.test/rates.xml"),anyInt(),anyString());verify(reader).read(eq("https://second.example.test/rates.xml"),anyInt(),anyString());
 }
}
