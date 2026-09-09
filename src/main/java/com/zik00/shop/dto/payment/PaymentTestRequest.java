package com.zik00.shop.dto.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PaymentTestRequest(
        @NotBlank String paymentId,
        @NotBlank @Pattern(regexp = "success|failure") String result
) {}
