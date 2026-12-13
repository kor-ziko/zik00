package com.zik00.admin.service.agency_management.dashboard;

import com.zik00.admin.dto.agency_management.dashboard.AgencyDashboardResponse;
import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.dto.agency_management.payment_history.PaymentHistoryResponse;
import com.zik00.admin.service.agency_management.order_products.OrderProductService;
import com.zik00.admin.service.agency_management.payment_history.PaymentHistoryService;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class AgencyDashboardService {
    private final OrderProductService orderProductService;
    private final PaymentHistoryService paymentHistoryService;

    public AgencyDashboardService(OrderProductService orderProductService, PaymentHistoryService paymentHistoryService) {
        this.orderProductService = orderProductService;
        this.paymentHistoryService = paymentHistoryService;
    }

    public AgencyDashboardResponse get() {
        List<OrderProductResponse> products = orderProductService.findAll();
        List<PaymentHistoryResponse> payments = paymentHistoryService.findAll();
        Map<String, Set<String>> statusesByOrder = new LinkedHashMap<>();
        for (OrderProductResponse product : products) {
            statusesByOrder.computeIfAbsent(product.orderNumber(), ignored -> new java.util.HashSet<>())
                    .add(product.orderStatus());
        }
        long completedOrders = statusesByOrder.values().stream()
                .filter(statuses -> statuses.equals(Set.of("배송완료"))).count();
        long cancelledOrders = statusesByOrder.values().stream()
                .filter(statuses -> statuses.equals(Set.of("취소"))).count();
        long totalOrders = payments.size();
        long todayOrders = payments.stream().filter(item -> LocalDate.now().equals(item.paidDate())).count();
        Map<String, Long> totalPaymentAmounts = new LinkedHashMap<>();
        payments.forEach(payment -> totalPaymentAmounts.merge(
                payment.currency() == null || payment.currency().isBlank() ? "JPY" : payment.currency(),
                payment.paymentAmount(), Long::sum));
        return new AgencyDashboardResponse(
                totalOrders, todayOrders, Math.max(0, totalOrders - completedOrders - cancelledOrders),
                completedOrders, totalPaymentAmounts,
                products.stream().limit(5).toList(), payments.stream().limit(5).toList()
        );
    }
}
