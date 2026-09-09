package com.zik00.shop.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PurchaseFulfillmentTest {
    @Test
    void normalizesTrackingNumber() {
        PurchaseFulfillment fulfillment = new PurchaseFulfillment(1L, null);

        fulfillment.changeTrackingNumber("  JP-123  ");
        assertThat(fulfillment.getTrackingNumber()).isEqualTo("JP-123");

        fulfillment.changeTrackingNumber(" ");
        assertThat(fulfillment.getTrackingNumber()).isNull();
    }

    @Test
    void keepsShipmentBlockedUntilExtraFeeIsPaid() {
        PurchaseFulfillment fulfillment = new PurchaseFulfillment(1L, null, 1_000, 25_000L);

        assertThat(fulfillment.recordActualWeight(2_000, 30_000L)).isTrue();
        assertThat(fulfillment.hasPendingExtraPayment()).isTrue();
        assertThat(fulfillment.getExtraShippingFeeJpy()).isEqualTo(5_000L);

        fulfillment.markExtraPaymentPaid();
        fulfillment.recordActualWeight(2_000, 30_000L);
        assertThat(fulfillment.getExtraPaymentStatus()).isEqualTo("PAID");
    }
}
