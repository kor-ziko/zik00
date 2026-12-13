package com.zik00.shop.service.payment;

import com.zik00.shop.repository.DeliveryAddressRepository;
import com.zik00.shop.repository.PurchaseFulfillmentRepository;
import com.zik00.shop.repository.PurchaseRepository;
import com.zik00.shop.repository.cart.CartRepository;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentAdminIntegrationTest {
    private final PurchaseRepository purchases = mock(PurchaseRepository.class);
    private final PurchaseFulfillmentRepository fulfillments = mock(PurchaseFulfillmentRepository.class);
    private final PaymentTransactionRepository transactions = mock(PaymentTransactionRepository.class);
    private final PendingPaymentStore pending = mock(PendingPaymentStore.class);
    private final EximbayGateway gateway = mock(EximbayGateway.class);
    private final ShippingPaymentService shipping = mock(ShippingPaymentService.class);
    private final PaymentService service = new PaymentService(
            mock(AuthenticatedUserService.class), mock(CartRepository.class), mock(DeliveryAddressRepository.class),
            purchases, fulfillments, transactions, pending, gateway, mock(OperatingExchangeRateService.class),
            mock(LandedPriceService.class), mock(ProductDetailService.class), 3000, new ObjectMapper());

    private void payment(boolean test, Long invoiceId) {
        service.shippingPayments(shipping);
        var item = new PendingPaymentStore.PendingItem(10, "product", "상품", null,
                "https://www.11st.co.kr/products/123", 1000, 1, 1000,
                Map.of("size", "M"), 500, 200, 1000, "JPY");
        when(pending.find("payment-admin-test")).thenReturn(Optional.of(new PendingPaymentStore.PendingPayment(
                "payment-admin-test", 7, 1, "상품", 1200, "JPY", "JP", List.of(item),
                1000, 0, 0, 200, invoiceId)));
        when(gateway.testMode()).thenReturn(test);
        when(gateway.verify("verified")).thenReturn(new EximbayGateway.Result(
                "payment-admin-test", 1200, "JPY", EximbayGateway.PaymentState.PAID, ""));
    }

    @Test
    void paidOrdersPreserveSourceInformationForManualOrderManagement() {
        payment(false, null);
        service.processEximbayResult("verified");
        verify(fulfillments).save(argThat(fulfillment ->
                "https://www.11st.co.kr/products/123".equals(fulfillment.getSourceUrl())
                        && fulfillment.getSourceUnitPrice() == 1000
                        && "JPY".equals(fulfillment.getSourceCurrency())
                        && "JPY".equals(fulfillment.getPaymentCurrency())
                        && fulfillment.getChargedShippingFeeJpy() == 200));
        verify(purchases).saveAll(argThat(saved -> ((List<?>) saved).size() == 1));
    }

    @Test
    void gatewayTestPaymentsRemainTestTransactions() {
        payment(true, null);
        service.processEximbayResult("verified");
        verify(transactions).save(argThat(transaction -> "TEST_PAID".equals(transaction.getPaymentStatus())));
    }

    @Test
    void shippingInvoicePaymentsSettleTheInvoiceWithoutCreatingProductOrders() {
        payment(false, 17L);
        var result = service.processEximbayResult("verified");
        assertThat(result.state()).isEqualTo(EximbayGateway.PaymentState.PAID);
        verify(shipping).result(argThat(payment -> payment.shippingInvoiceId() == 17), any(), eq(false));
        verify(purchases, never()).saveAll(any());
    }
}
