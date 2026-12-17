package com.zik00.admin.controller.agency_management.fulfillment;
import com.zik00.admin.service.agency_management.fulfillment.FulfillmentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/agency-management/fulfillment")
public class FulfillmentWorkflowController {
    private final FulfillmentWorkflowService service;
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.shop.service.integrations.DeliveryTrackingGateway tracking;
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.admin.repository.agency_management.fulfillment.ParcelRepository parcelRepository;
    @GetMapping("/parcels/{id}/tracking") public Object tracking(@PathVariable long id){var parcel=parcelRepository.findById(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));return tracking.track(parcel.getCarrier(),parcel.getTrackingNumber());}
    private final com.zik00.admin.service.agency_management.fulfillment.DirectRefundService refunds;
    public FulfillmentWorkflowController(FulfillmentWorkflowService service, com.zik00.admin.service.agency_management.fulfillment.DirectRefundService refunds){this.service=service;this.refunds=refunds;}
    @PostMapping("/adjustments/{id}/pg-refund") public Object refund(@PathVariable long id,@Valid @RequestBody FulfillmentWorkflowService.Action input,java.security.Principal actor){return refunds.refund(id,input.version(),input.confirmed(),actor.getName());}
    @GetMapping("/inspections") public Object inspections(){return service.inspectionList();}
    @PostMapping("/inspections/{id}") public Object inspect(@PathVariable long id,@Valid @RequestBody FulfillmentWorkflowService.InspectionInput input){return service.inspect(id,input);}
    @PostMapping("/purchases/{id}") public Object purchase(@PathVariable long id,@Valid @RequestBody FulfillmentWorkflowService.PurchaseInput input){return service.purchase(id,input);}
    @GetMapping("/parcels") public Object parcels(){return service.parcels();}
    @PostMapping("/parcels") public Object pack(@Valid @RequestBody FulfillmentWorkflowService.ParcelInput input){return service.pack(input);}
    @PostMapping("/parcels/{id}/{action}") public Object parcel(@PathVariable long id,@PathVariable String action,@Valid @RequestBody FulfillmentWorkflowService.Action input){return service.parcelAction(id,action,input);}
    @GetMapping("/adjustments") public Object adjustments(){return service.adjustments();}
    @PostMapping("/adjustments") public Object adjustment(@Valid @RequestBody FulfillmentWorkflowService.AdjustmentInput input){return service.adjustment(input);}
    @PostMapping("/adjustments/{id}/{action}") public Object adjustmentAction(@PathVariable long id,@PathVariable String action,@Valid @RequestBody FulfillmentWorkflowService.Action input){return service.adjustmentAction(id,action,input);}
    @GetMapping("/orders/{id}/events") public Object events(@PathVariable long id){return service.events(id);}
    @GetMapping("/orders/{id}/details") public Object details(@PathVariable long id){return service.details(id);}
    @GetMapping("/orders/{id}/refundable") public Object refundable(@PathVariable long id,@RequestParam String currency){return java.util.Map.of("amount",service.refundable(id,currency),"currency",currency);}
}
