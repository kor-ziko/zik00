package com.zik00.admin.controller.agency_management.order_products;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.dto.agency_management.order_products.OrderStatusUpdateRequest;
import com.zik00.admin.dto.agency_management.order_products.TrackingNumberUpdateRequest;
import com.zik00.admin.dto.agency_management.order_products.ActualWeightUpdateRequest;
import com.zik00.admin.service.agency_management.order_products.OrderProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/agency-management/order-products")
public class OrderProductController {
    private final OrderProductService service;

    public OrderProductController(OrderProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<OrderProductResponse> findAll(
            @org.springframework.web.bind.annotation.RequestParam(defaultValue="") String q,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue="ALL") String type) {
        return service.search(q, type);
    }

    @PatchMapping("/{purchaseId}/status")
    public OrderProductResponse updateStatus(
            @PathVariable long purchaseId,
            @Valid @RequestBody OrderStatusUpdateRequest request
    ) {
        return service.updateStatus(purchaseId, request.orderStatus());
    }

    @PatchMapping("/{purchaseId}/tracking-number")
    public OrderProductResponse updateTrackingNumber(
            @PathVariable long purchaseId,
            @Valid @RequestBody TrackingNumberUpdateRequest request
    ) {
        return service.updateTrackingNumber(purchaseId, request.trackingNumber());
    }

    @PatchMapping("/{purchaseId}/actual-weight")
    public OrderProductResponse updateActualWeight(
            @PathVariable long purchaseId,
            @Valid @RequestBody ActualWeightUpdateRequest request
    ) {
        return service.updateActualWeight(purchaseId, request.actualPackedWeightGrams());
    }

    @PatchMapping("/{purchaseId}/extra-payment-paid")
    public OrderProductResponse markExtraPaymentPaid(@PathVariable long purchaseId) {
        return service.markExtraPaymentPaid(purchaseId);
    }
}
