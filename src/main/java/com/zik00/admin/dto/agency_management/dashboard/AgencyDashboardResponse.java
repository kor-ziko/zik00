package com.zik00.admin.dto.agency_management.dashboard;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.dto.agency_management.payment_history.PaymentHistoryResponse;
import java.util.List;
import java.util.Map;

public record AgencyDashboardResponse(
        long totalOrders,
        long todayOrders,
        long inProgressOrders,
        long completedOrders,
        Map<String, Long> totalPaymentAmounts,
        List<OrderProductResponse> recentOrderProducts,
        List<PaymentHistoryResponse> recentPayments
) {
}
