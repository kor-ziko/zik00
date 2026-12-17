package com.zik00.shop.controller.mypage;
import com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.payment.AdjustmentPaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mypage/fulfillment")
public class FulfillmentCustomerController {
    private final FulfillmentWorkflowService service;private final AuthenticatedUserService auth;private final AdjustmentPaymentService payment;
    public FulfillmentCustomerController(FulfillmentWorkflowService service,AuthenticatedUserService auth,AdjustmentPaymentService payment){this.service=service;this.auth=auth;this.payment=payment;}
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.shop.repository.PurchaseRepository purchases;
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.shop.repository.PurchaseFulfillmentRepository fulfillments;
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.shop.repository.WarehouseOrderRepository orders;
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.admin.repository.agency_management.fulfillment.ParcelRepository parcels;

    @org.springframework.beans.factory.annotation.Autowired private com.zik00.shop.service.integrations.DeliveryTrackingGateway trackingGateway;
    public record Tracking(String state, String carrier, String trackingNumber, java.time.Instant shippedAt, java.time.Instant deliveredAt,com.zik00.shop.service.integrations.DeliveryTrackingGateway.Live live) {}

    @GetMapping("/tracking/{purchaseId}")
    public Tracking tracking(@PathVariable long purchaseId) {
        long member = auth.getCurrentUser().getMemberId();
        var purchase = purchases.findById(purchaseId).filter(row -> row.getMemberId() == member)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        return orders.findByPurchaseId(purchaseId).flatMap(order -> parcels.forOrder(order.getId()))
                .filter(row -> row.getMemberId() == member)
                .map(row -> new Tracking(row.getState(), row.getCarrier(), row.getTrackingNumber(), row.getShippedAt(), row.getDeliveredAt(),trackingGateway.track(row.getCarrier(),row.getTrackingNumber())))
                .orElseGet(() -> new Tracking(purchase.getOrderStatus(), null,
                    fulfillments.findById(purchaseId).map(row -> row.getTrackingNumber()).orElse(null), null, null,trackingGateway.track(null,null)));
    }

    public record Country(@Pattern(regexp="[A-Z]{2}")String countryCode){}
    public record CustomerAdjustment(long id,long warehouseOrderId,String kind,String reason,String currency,long amount,String state,String memo,java.time.Instant completedAt){}
    public record CustomerParcel(long id,java.util.List<Long> orderIds,String destination,String state,String carrier,String trackingNumber,java.time.Instant shippedAt){}
    @GetMapping public Object all(){long id=auth.getCurrentUser().getMemberId();return java.util.Map.of(
        "parcels",service.memberParcels(id).stream().map(p->new CustomerParcel(p.getId(),p.getOrderIds(),p.getDestination(),p.getState(),p.getCarrier(),p.getTrackingNumber(),p.getShippedAt())).toList(),
        "adjustments",service.memberAdjustments(id).stream().map(a->new CustomerAdjustment(a.getId(),a.getWarehouseOrderId(),a.getKind(),a.getReason(),a.getCurrency(),a.getAmount(),a.getState(),a.getMemo(),a.getCompletedAt())).toList());}
    @PostMapping("/adjustments/{id}/payment") public Object prepare(@PathVariable long id,@Valid @RequestBody Country country){return payment.prepare(id,country.countryCode()==null?"JP":country.countryCode());}
}
