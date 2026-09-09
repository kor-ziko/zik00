package com.zik00.shop.service.product.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DailyDisplayExchangeRateServiceTest {
    @Test
    void parsesEcbRatesAndConvertsBetweenCurrencies() throws Exception {
        String xml = """
                <Envelope><Cube><Cube time="2026-09-08"><Cube currency="JPY" rate="180"/>
                <Cube currency="KRW" rate="1800"/><Cube currency="USD" rate="1.2"/></Cube></Cube></Envelope>
                """;
        var service = new DailyDisplayExchangeRateService("https://example.invalid");

        var snapshot = service.parse(xml);

        assertThat(snapshot.date().toString()).isEqualTo("2026-09-08");
        assertThat(snapshot.perEuro().get("USD")).isEqualByComparingTo(new BigDecimal("1.2"));
    }
}
