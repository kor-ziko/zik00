package com.zik00.admin.dto.agency_management.dashboard;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.dto.agency_management.payment_history.PaymentHistoryResponse;
import java.util.List;

public record AgencyDashboardResponse(
        long totalOrders,
        long todayOrders,
        long inProgressOrders,
        long completedOrders,
        long totalPaymentAmount,
        List<OrderProductResponse> recentOrderProducts,
        List<PaymentHistoryResponse> recentPayments
) {
}
