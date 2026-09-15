package com.zik00.shop.dto.payment;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record PaymentPrepareRequest(
        @NotEmpty List<@Positive Long> cartItemIds,
        @Positive long deliveryAddressId,
        @Pattern(regexp = "JPY|KRW|USD|GBP|CAD|AUD|NZD|SGD|EUR|CNY|HKD|THB|PHP|MYR|CHF") String paymentCurrency,
        @Pattern(regexp = "[A-Z]{2}") String countryCode
) {
}
