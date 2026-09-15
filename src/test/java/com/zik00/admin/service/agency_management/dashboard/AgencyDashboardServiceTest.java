package com.zik00.admin.service.agency_management.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zik00.admin.dto.agency_management.payment_history.PaymentHistoryResponse;
import com.zik00.admin.service.agency_management.order_products.OrderProductService;
import com.zik00.admin.service.agency_management.payment_history.PaymentHistoryService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AgencyDashboardServiceTest {
    @Test
    void keepsPaymentTotalsSeparatedByActualCurrency() {
        OrderProductService orders = mock(OrderProductService.class);
        PaymentHistoryService payments = mock(PaymentHistoryService.class);
        when(orders.findAll()).thenReturn(List.of());
        when(payments.findAll()).thenReturn(List.of(
                payment(10_000, "KRW"), payment(20_000, "KRW"), payment(500, "JPY")
        ));

        var result = new AgencyDashboardService(orders, payments).get();

        assertThat(result.totalPaymentAmounts()).containsEntry("KRW", 30_000L).containsEntry("JPY", 500L);
        assertThat(result.recentPayments().getFirst().currency()).isEqualTo("KRW");
    }

    private PaymentHistoryResponse payment(long amount, String currency) {
        return new PaymentHistoryResponse("order-" + amount, 1L, "회원", 1, amount, currency, "결제완료", LocalDate.now());
    }
}
