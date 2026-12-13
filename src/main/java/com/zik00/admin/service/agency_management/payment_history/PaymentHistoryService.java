package com.zik00.admin.service.agency_management.payment_history;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.dto.agency_management.payment_history.PaymentHistoryResponse;
import com.zik00.admin.service.agency_management.order_products.OrderProductService;
import com.zik00.shop.domain.payment.PaymentTransaction;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class PaymentHistoryService {
    private final OrderProductService orderProductService;
    private final PaymentTransactionRepository paymentRepository;

    public PaymentHistoryService(OrderProductService orderProductService, PaymentTransactionRepository paymentRepository) {
        this.orderProductService = orderProductService;
        this.paymentRepository = paymentRepository;
    }

    public List<PaymentHistoryResponse> findAll() {
        Map<String, PaymentAccumulator> payments = new LinkedHashMap<>();
        for (OrderProductResponse item : orderProductService.findAll()) {
            payments.computeIfAbsent(item.orderNumber(), ignored -> new PaymentAccumulator(item)).add(item);
        }
        Map<String, PaymentHistoryResponse> results = new LinkedHashMap<>();
        for (PaymentTransaction payment : paymentRepository.findAllByOrderByPaidAtDescIdDesc()) {
            PaymentAccumulator products = payments.get(payment.getOrderNumber());
            results.put(payment.getOrderNumber(), new PaymentHistoryResponse(
                    payment.getOrderNumber(), payment.getMemberId(),
                    products == null ? "회원 #" + payment.getMemberId() : products.first.memberName(),
                    products == null ? 0 : products.productCount, payment.getPaymentAmount(),
                    payment.getCurrency(),
                    "TEST_PAID".equals(payment.getPaymentStatus()) ? "테스트 결제완료" : "결제완료",
                    payment.getPaidAt().toLocalDate()
            ));
        }
        payments.forEach((orderNumber, products) -> results.putIfAbsent(orderNumber, products.response()));
        return List.copyOf(results.values());
    }

    private static final class PaymentAccumulator {
        private final OrderProductResponse first;
        private int productCount;
        private long paymentAmount;
        private boolean cancelled;

        private PaymentAccumulator(OrderProductResponse first) {
            this.first = first;
        }

        private void add(OrderProductResponse item) {
            productCount++;
            paymentAmount += item.paymentAmount();
            cancelled |= "취소".equals(item.orderStatus());
        }

        private PaymentHistoryResponse response() {
            return new PaymentHistoryResponse(
                    first.orderNumber(), first.memberId(), first.memberName(), productCount, paymentAmount,
                    first.paymentCurrency(),
                    cancelled ? "일부/전체 취소" : "결제완료", first.orderedDate()
            );
        }
    }
}
