package com.zik00.admin.dto.agency_management.order_products;

import java.time.LocalDate;

public record OrderProductResponse(
        long purchaseId,
        String orderNumber,
        long memberId,
        String memberName,
        String productName,
        int quantity,
        int paymentAmount,
        String paymentCurrency,
        Long sourceUnitPrice,
        String sourceCurrency,
        String orderStatus,
        LocalDate orderedDate,
        String imageUrl,
        String sourceUrl,
        String trackingNumber,
        Integer estimatedPackedWeightGrams,
        Integer actualPackedWeightGrams,
        long extraShippingFeeJpy,
        String extraPaymentStatus
) {
}
