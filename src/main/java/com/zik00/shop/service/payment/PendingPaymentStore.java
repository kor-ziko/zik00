package com.zik00.shop.service.payment;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class PendingPaymentStore {
    private static final String KEY_PREFIX = "shop:payment:pending:";
    private static final Duration TTL = Duration.ofDays(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public PendingPaymentStore(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(PendingPayment payment) {
        try {
            redisTemplate.opsForValue().set(key(payment.paymentId()), objectMapper.writeValueAsString(payment), TTL);
        } catch (JacksonException exception) {
            throw new IllegalStateException("결제 준비 정보를 저장하지 못했습니다.", exception);
        }
    }

    public Optional<PendingPayment> find(String paymentId) {
        String value = redisTemplate.opsForValue().get(key(paymentId));
        if (value == null || value.isBlank()) return Optional.empty();
        try {
            return Optional.of(objectMapper.readValue(value, PendingPayment.class));
        } catch (JacksonException exception) {
            throw new IllegalStateException("결제 준비 정보를 읽지 못했습니다.", exception);
        }
    }

    public void delete(String paymentId) {
        redisTemplate.delete(key(paymentId));
    }

    private String key(String paymentId) {
        return KEY_PREFIX + paymentId;
    }

    public record PendingPayment(
            String paymentId,
            long memberId,
            long deliveryAddressId,
            String orderName,
            long totalAmount,
            String currency,
            String countryCode,
            List<PendingItem> items,
            long productAmount,
            long domesticShippingFee,
            long agencyFee,
            long estimatedShippingFee,
            Long shippingInvoiceId,
            Long adjustmentId
    ) {
        public PendingPayment(String paymentId, long memberId, long deliveryAddressId, String orderName,
                              long totalAmount, String currency, List<PendingItem> items, long productAmount,
                              long domesticShippingFee, long agencyFee, long estimatedShippingFee) {
            this(paymentId, memberId, deliveryAddressId, orderName, totalAmount, currency, null, items,
                    productAmount, domesticShippingFee, agencyFee, estimatedShippingFee, null, null);
        }
        public PendingPayment(String paymentId,long memberId,long deliveryAddressId,String orderName,long totalAmount,String currency,String countryCode,List<PendingItem> items,long productAmount,long domesticShippingFee,long agencyFee,long estimatedShippingFee){this(paymentId,memberId,deliveryAddressId,orderName,totalAmount,currency,countryCode,items,productAmount,domesticShippingFee,agencyFee,estimatedShippingFee,null);}
        public PendingPayment(String paymentId,long memberId,long deliveryAddressId,String orderName,long totalAmount,String currency,String countryCode,List<PendingItem> items,long productAmount,long domesticShippingFee,long agencyFee,long estimatedShippingFee,Long shippingInvoiceId){this(paymentId,memberId,deliveryAddressId,orderName,totalAmount,currency,countryCode,items,productAmount,domesticShippingFee,agencyFee,estimatedShippingFee,shippingInvoiceId,null);}
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record PendingItem(
            long cartItemId,
            String productId,
            String productName,
            String imageUrl,
            String sourceUrl,
            long unitPrice,
            int quantity,
            long subtotal,
            Map<String, String> selectedOptions,
            int estimatedPackedWeightGrams,
            long chargedShippingFeeJpy,
            long sourceUnitPrice,
            String sourceCurrency
    ) {
        public PendingItem(long cartItemId, String productId, String productName, String imageUrl,
                           long unitPrice, int quantity, long subtotal, Map<String, String> selectedOptions,
                           int estimatedPackedWeightGrams, long chargedShippingFeeJpy) {
            this(cartItemId, productId, productName, imageUrl, null, unitPrice, quantity, subtotal,
                    selectedOptions, estimatedPackedWeightGrams, chargedShippingFeeJpy, 0, null);
        }
    }
}
