package com.zik00.admin.service.agency_management.fulfillment;

import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.*;
import com.zik00.admin.repository.agency_management.fulfillment.*;
import com.zik00.admin.repository.agency_management.warehouse.WarehouseAdminOrderRepository;
import com.zik00.admin.repository.agency_management.order_products.AgencyOrderRepository;
import com.zik00.admin.repository.agency_management.shipping.ShippingInvoiceRepository;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.shop.domain.payment.PaymentTransaction;
import com.zik00.shop.service.payment.EximbayGateway;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.Set;

@Service
public class DirectRefundService {
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.mypage.MemberRewardService rewards;
    private final AdjustmentRepository adjustments;
    private final WarehouseAdminOrderRepository orders;
    private final AgencyOrderRepository purchases;
    private final ShippingInvoiceRepository invoices;
    private final PaymentTransactionRepository payments;
    private final FulfillmentEventRepository events;
    private final EximbayGateway gateway;
    private final TransactionTemplate transaction;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entities;

    public DirectRefundService(AdjustmentRepository adjustments, WarehouseAdminOrderRepository orders,
            AgencyOrderRepository purchases, ShippingInvoiceRepository invoices, PaymentTransactionRepository payments,
            FulfillmentEventRepository events, EximbayGateway gateway, PlatformTransactionManager manager) {
        this.adjustments = adjustments;
        this.orders = orders;
        this.purchases = purchases;
        this.invoices = invoices;
        this.payments = payments;
        this.events = events;
        this.gateway = gateway;
        this.transaction = new TransactionTemplate(manager);
    }

    public Adjustment refund(long id, long version, boolean confirmed, String actor) {
        if (!confirmed || !gateway.configured() || gateway.sandbox())
            throw new IllegalArgumentException("실제 환불 확인과 운영 PG 설정이 필요합니다.");
        transaction.executeWithoutResult(status -> {
            var adjustment = lock(id);
            if (!"REFUND".equals(adjustment.getKind()) || adjustment.getVersion() != version
                    || !Set.of("PENDING", "REFUND_PENDING").contains(adjustment.getState()))
                throw new IllegalArgumentException("환불 대기 상태를 다시 조회해 주세요.");
            originalPayment(adjustment);
            adjustment.startRefund();
        });
        return transaction.execute(status -> {
            var adjustment = lock(id);
            if ("REFUNDED".equals(adjustment.getState())) return adjustment;
            if (!"REFUND_PENDING".equals(adjustment.getState())) throw new IllegalArgumentException("환불 요청 상태를 확인해 주세요.");
            var payment = originalPayment(adjustment);
            entities.refresh(payment, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            String reference = gateway.refund(payment.getOrderNumber(), payment.getCurrency(), payment.getPaymentAmount(),
                    adjustment.getAmount(), "KF-R-" + id);
            adjustment.complete(reference, actor);
            if(rewards!=null)rewards.reconcile(adjustment.getMemberId());
            events.save(new Event(adjustment.getWarehouseOrderId(), "REFUND_PG", "정산 #" + id + " / " + reference, actor));
            return adjustments.saveAndFlush(adjustment);
        });
    }

    private Adjustment lock(long id) {
        var row = adjustments.findById(id).orElseThrow(() -> new IllegalArgumentException("환불 건이 없습니다."));
        orders.locked(row.getWarehouseOrderId()).orElseThrow();
        entities.refresh(row, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        return row;
    }

    private PaymentTransaction originalPayment(Adjustment adjustment) {
        var order = orders.findById(adjustment.getWarehouseOrderId()).orElseThrow();
        String paymentId = null;
        if ("KRW".equals(adjustment.getCurrency())) {
            paymentId = invoices.findByWarehouseOrderId(order.getId()).filter(invoice -> "PAID".equals(invoice.getState()))
                    .map(invoice -> invoice.getActivePaymentId()).orElse(null);
        }
        if (paymentId == null && order.getPurchaseId() != null) {
            paymentId = purchases.findById(order.getPurchaseId()).orElseThrow().getOrderNumber();
        }
        if (paymentId == null) throw new IllegalArgumentException("연결된 PG 결제를 찾을 수 없습니다.");
        return payments.findByOrderNumber(paymentId).filter(payment -> "PAID".equals(payment.getPaymentStatus())
                && payment.getMemberId() == adjustment.getMemberId() && payment.getCurrency().equals(adjustment.getCurrency())
                && payment.getPaymentAmount() >= adjustment.getAmount())
                .orElseThrow(() -> new IllegalArgumentException("환불 금액과 통화에 맞는 원 PG 결제가 없습니다."));
    }
}
