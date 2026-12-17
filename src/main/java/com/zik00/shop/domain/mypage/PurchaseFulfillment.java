package com.zik00.shop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Getter
@Entity
@Table(name = "purchase_fulfillment")
public class PurchaseFulfillment {
    @jakarta.persistence.Lob
    @Column(name="selected_options_json",columnDefinition="LONGTEXT")
    private String selectedOptionsJson;

    public PurchaseFulfillment withSelectedOptions(String json) {selectedOptionsJson=json==null||"null".equals(json)?null:json;return this;}
    @Id
    @Column(name = "purchase_id")
    private Long purchaseId;

    @Column(name = "image_url", length = 1500)
    private String imageUrl;

    @Column(name = "tracking_number", length = 100)
    private String trackingNumber;

    @Column(name = "source_url", length = 2000)
    private String sourceUrl;

    @Column(name = "source_unit_price")
    private Long sourceUnitPrice;

    @Column(name = "source_currency", length = 10)
    private String sourceCurrency;

    @Column(name = "payment_currency", length = 10)
    private String paymentCurrency;

    @Column(name = "estimated_packed_weight_grams")
    private Integer estimatedPackedWeightGrams;

    @Column(name = "charged_shipping_fee_jpy")
    private Long chargedShippingFeeJpy;

    @Column(name = "actual_packed_weight_grams")
    private Integer actualPackedWeightGrams;

    @Column(name = "extra_shipping_fee_jpy", nullable = false)
    private long extraShippingFeeJpy;

    @Column(name = "extra_payment_status", nullable = false, length = 20)
    private String extraPaymentStatus = "NOT_REQUIRED";

    protected PurchaseFulfillment() {
    }

    public PurchaseFulfillment(long purchaseId, String imageUrl) {
        this(purchaseId, imageUrl, null, null);
    }

    public PurchaseFulfillment(long purchaseId, String imageUrl, Integer estimatedPackedWeightGrams, Long chargedShippingFeeJpy) {
        this(purchaseId, imageUrl, estimatedPackedWeightGrams, chargedShippingFeeJpy, null);
    }

    public PurchaseFulfillment(long purchaseId, String imageUrl, Integer estimatedPackedWeightGrams,
                               Long chargedShippingFeeJpy, String sourceUrl) {
        this(purchaseId, imageUrl, estimatedPackedWeightGrams, chargedShippingFeeJpy, sourceUrl, null, null);
    }

    public PurchaseFulfillment(long purchaseId, String imageUrl, Integer estimatedPackedWeightGrams,
                               Long chargedShippingFeeJpy, String sourceUrl, Long sourceUnitPrice,
                               String sourceCurrency) {
        this(purchaseId, imageUrl, estimatedPackedWeightGrams, chargedShippingFeeJpy, sourceUrl,
                sourceUnitPrice, sourceCurrency, null);
    }

    public PurchaseFulfillment(long purchaseId, String imageUrl, Integer estimatedPackedWeightGrams,
                               Long chargedShippingFeeJpy, String sourceUrl, Long sourceUnitPrice,
                               String sourceCurrency, String paymentCurrency) {
        this.purchaseId = purchaseId;
        this.imageUrl = normalize(imageUrl);
        this.estimatedPackedWeightGrams = estimatedPackedWeightGrams;
        this.chargedShippingFeeJpy = chargedShippingFeeJpy;
        this.sourceUrl = normalize(sourceUrl);
        this.sourceUnitPrice = sourceUnitPrice;
        this.sourceCurrency = normalize(sourceCurrency);
        this.paymentCurrency = normalize(paymentCurrency);
    }

    public boolean recordActualWeight(int grams, long actualShippingFeeJpy) {
        if (grams <= 0) throw new IllegalArgumentException("실측 포장 무게를 입력해 주세요.");
        long previousExtra = extraShippingFeeJpy;
        String previousStatus = extraPaymentStatus;
        actualPackedWeightGrams = grams;
        extraShippingFeeJpy = Math.max(0, actualShippingFeeJpy - (chargedShippingFeeJpy == null ? 0 : chargedShippingFeeJpy));
        extraPaymentStatus = extraShippingFeeJpy > 0
                ? extraShippingFeeJpy == previousExtra && "PAID".equals(previousStatus) ? "PAID" : "PENDING"
                : "NOT_REQUIRED";
        return extraShippingFeeJpy > 0 && extraShippingFeeJpy != previousExtra;
    }

    public void markExtraPaymentPaid() {
        if (extraShippingFeeJpy <= 0) throw new IllegalArgumentException("추가 결제 금액이 없습니다.");
        extraPaymentStatus = "PAID";
    }

    public boolean hasPendingExtraPayment() {
        return "PENDING".equals(extraPaymentStatus);
    }

    public void changeTrackingNumber(String value) {
        String normalized = normalize(value);
        if (normalized != null && normalized.length() > 100) {
            throw new IllegalArgumentException("운송장 번호는 100자 이하로 입력해 주세요.");
        }
        trackingNumber = normalized;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
