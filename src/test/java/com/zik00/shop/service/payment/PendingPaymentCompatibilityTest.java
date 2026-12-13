package com.zik00.shop.service.payment;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class PendingPaymentCompatibilityTest {
    @Test void readsPaymentsPreparedBeforeTheFeatureWasRemoved() {
        var redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("shop:payment:pending:old-payment")).thenReturn("""
                {"paymentId":"old-payment","memberId":7,"deliveryAddressId":1,"orderName":"상품",
                 "totalAmount":1000,"currency":"JPY","countryCode":"JP",
                 "items":[{"cartItemId":1,"productId":"product-1","productName":"상품","unitPrice":1000,
                  "quantity":1,"subtotal":1000,"selectedOptions":{},"estimatedPackedWeightGrams":500,
                  "chargedShippingFeeJpy":0,"sourceUnitPrice":1000,"sourceCurrency":"JPY",
                  "automaticPurchaseLimit":1000}],
                 "productAmount":1000,"domesticShippingFee":0,"agencyFee":0,"estimatedShippingFee":0}
                """);
        var mapper = new ObjectMapper();
        var payment = new PendingPaymentStore(redis, mapper).find("old-payment").orElseThrow();
        assertThat(payment.totalAmount()).isEqualTo(1000);
        assertThat(payment.items().getFirst().productName()).isEqualTo("상품");
        assertThat(mapper.writeValueAsString(payment)).doesNotContain("automaticPurchaseLimit");
    }
}
