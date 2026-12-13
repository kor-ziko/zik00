package com.zik00.admin.service.agency_management.payment_history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.service.agency_management.order_products.OrderProductService;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentHistoryServiceTest {
    @Test
    void groupsProductsByOrderAndSumsProductPaymentAmount() {
        OrderProductService orders = mock(OrderProductService.class);
        LocalDate date = LocalDate.of(2026, 9, 8);
        when(orders.findAll()).thenReturn(List.of(
                new OrderProductResponse(1, "order-1", 7, "회원", "상품 A", 1, 1200, "JPY", null, null, "결제완료", date, null, null, null, null, null, 0, "NOT_REQUIRED"),
                new OrderProductResponse(2, "order-1", 7, "회원", "상품 B", 2, 800, "JPY", null, null, "결제완료", date, null, null, null, null, null, 0, "NOT_REQUIRED")
        ));

        PaymentTransactionRepository repository = mock(PaymentTransactionRepository.class);
        when(repository.findAllByOrderByPaidAtDescIdDesc()).thenReturn(List.of());
        var payments = new PaymentHistoryService(orders, repository).findAll();

        assertThat(payments).hasSize(1);
        assertThat(payments.getFirst().productCount()).isEqualTo(2);
        assertThat(payments.getFirst().paymentAmount()).isEqualTo(2000);
    }
}
