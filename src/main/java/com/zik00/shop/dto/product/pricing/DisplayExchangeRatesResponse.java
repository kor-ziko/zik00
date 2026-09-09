package com.zik00.shop.dto.product.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record DisplayExchangeRatesResponse(
        String targetCurrency,
        LocalDate effectiveDate,
        Map<String, BigDecimal> rates
) {
}
