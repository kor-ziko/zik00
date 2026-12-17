package com.zik00.shop.dto.mypage;

import java.time.LocalDate;

import com.zik00.shop.domain.Purchase;
import lombok.Getter;

@Getter
public class PurchaseResponse {
    private long purchaseId;
    private final String orderNumber;
    private final String productName;
    private final int quantity;
    private final int paymentAmount;
    private final String orderStatus;
    private final LocalDate orderedDate;
    private final String imageUrl;
    private final String trackingNumber;
    private String paymentCurrency;

    public PurchaseResponse withPaymentCurrency(String currency) {
        this.paymentCurrency = currency;
        return this;
    }

    private PurchaseResponse(
            String orderNumber,
            String productName,
            int quantity,
            int paymentAmount,
            String orderStatus,
            LocalDate orderedDate,
            String imageUrl,
            String trackingNumber
    ) {
        this.orderNumber = orderNumber;
        this.productName = productName;
        this.quantity = quantity;
        this.paymentAmount = paymentAmount;
        this.orderStatus = orderStatus;
        this.orderedDate = orderedDate;
        this.imageUrl = imageUrl;
        this.trackingNumber = trackingNumber;
    }

    public static PurchaseResponse from(Purchase purchase, String imageUrl, String trackingNumber) {
        PurchaseResponse result = new PurchaseResponse(
                purchase.getOrderNumber(),
                purchase.getProductName(),
                purchase.getQuantity(),
                purchase.getPaymentAmount(),
                purchase.getOrderStatus(),
                purchase.getOrderedDate(), imageUrl, trackingNumber
        );
        result.purchaseId = purchase.getPurchaseId();
        return result;
    }
}
