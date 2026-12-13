package com.zik00.shop.dto.payment;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record PaymentPrepareRequest(
        @NotEmpty List<@Positive Long> cartItemIds,
        @Positive long deliveryAddressId,
        @jakarta.validation.constraints.Pattern(regexp = "[A-Z]{2}") String countryCode
) {
    public PaymentPrepareRequest(List<Long> cartItemIds, long deliveryAddressId) {
        this(cartItemIds, deliveryAddressId, null);
    }
}
