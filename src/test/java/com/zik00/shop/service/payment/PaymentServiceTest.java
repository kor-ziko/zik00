package com.zik00.shop.service.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.zik00.shop.domain.User;
import com.zik00.shop.repository.DeliveryAddressRepository;
import com.zik00.shop.repository.PurchaseRepository;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import com.zik00.shop.repository.cart.CartRepository;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class PaymentServiceTest {
    @Test
    void simulatedFailureDoesNotSaveAndSuccessDoes() {
        AuthenticatedUserService auth = mock(AuthenticatedUserService.class);
        CartRepository cart = mock(CartRepository.class);
        PurchaseRepository purchases = mock(PurchaseRepository.class);
        PaymentTransactionRepository payments = mock(PaymentTransactionRepository.class);
        PendingPaymentStore pendingStore = mock(PendingPaymentStore.class);
        EximbayGateway gateway = mock(EximbayGateway.class);
        User user = mock(User.class);
        PendingPaymentStore.PendingPayment pending = new PendingPaymentStore.PendingPayment(
                "payment-test", 7L, 1L, "테스트 상품", 1000L, "JPY",
                List.of(new PendingPaymentStore.PendingItem(
                        10L, "product-1", "테스트 상품", null, 1000L, 1, 1000L, Map.of(), 1_000, 0L
                )), 1000L, 0L, 0L, 0L
        );

        when(gateway.testSimulationEnabled()).thenReturn(true);
        when(auth.getCurrentUser()).thenReturn(user);
        when(user.getMemberId()).thenReturn(7L);
        when(pendingStore.find("payment-test")).thenReturn(java.util.Optional.of(pending));
        when(gateway.clientResultUrl(any(), any(), any())).thenAnswer(call -> call.getArgument(1).toString());

        PaymentService service = new PaymentService(
                auth, cart, mock(DeliveryAddressRepository.class), purchases,
                mock(PurchaseFulfillmentRepository.class), payments, pendingStore, gateway,
                mock(OperatingExchangeRateService.class), mock(LandedPriceService.class),
                mock(ProductDetailService.class), 3000L, mock(ObjectMapper.class)
        );

        assertThat(service.simulateResult("payment-test", false).redirectUrl()).isEqualTo("FAILED");
        verify(purchases, never()).saveAll(any());
        verify(pendingStore, never()).delete(any());

        assertThat(service.simulateResult("payment-test", true).redirectUrl()).isEqualTo("PAID");
        verify(purchases).saveAll(argThat(saved -> ((List<?>) saved).size() == 1));
        verify(payments).save(argThat(payment -> payment.getPaymentAmount() == 1000L
                && "JPY".equals(payment.getCurrency())
                && "TEST_PAID".equals(payment.getPaymentStatus())));
        verify(pendingStore).delete("payment-test");
    }
}
