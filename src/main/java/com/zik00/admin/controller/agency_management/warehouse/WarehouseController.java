package com.zik00.admin.controller.agency_management.warehouse;
import com.zik00.admin.service.agency_management.warehouse.WarehouseService;
import com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.*;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/admin/agency-management/warehouse")
public class WarehouseController{
 private final WarehouseService service;
 public WarehouseController(WarehouseService service){this.service=service;}
 @GetMapping("/carriers") public List<Map<String,String>> carriers(){return Arrays.stream(com.zik00.shop.domain.warehouse.ShippingCarrier.values()).map(carrier->Map.of("code",carrier.name(),"name",carrier.label())).toList();}
 @GetMapping("/order-numbers") public List<WarehouseService.OrderNumbers> numbers(@RequestParam List<Long> purchaseIds){return service.numbers(purchaseIds);}
 @GetMapping("/orders/{id}/tracking-editable") public boolean trackingEditable(@PathVariable long id){return service.trackingEditable(service.findOrder(id));}
 @GetMapping("/orders") public List<com.zik00.shop.dto.mypage.WarehouseOrderView> orders(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="ALL") String type,@RequestParam(required=false) Long memberId,@RequestParam(required=false) Long purchaseId){return service.orders(q,type,memberId,purchaseId);}
 @GetMapping("/orders/{id}") public WarehouseOrder order(@PathVariable long id){return service.findOrder(id);}
 @PatchMapping("/receipts/{id}/dates") public ReceiptView dates(@PathVariable long id,@Valid @RequestBody ReceiptDates request){return service.dates(id,request);}
 @PostMapping("/orders/purchases/{id}") public WarehouseOrder registerPurchase(@PathVariable long id){return service.registerPurchase(id);}
 @PatchMapping("/receipts/{id}") public ReceiptView update(@PathVariable long id,@Valid @RequestBody ReceiptDetails request){return service.update(id,request);}
 @PostMapping("/orders/import") public Map<String,Integer> importPurchases(){return Map.of("added",service.importPurchases());}
 @PatchMapping("/orders/{id}/references") public WarehouseOrder references(@PathVariable long id,@Valid @RequestBody References request){return service.references(id,request);}
 @GetMapping("/receipts") public List<ReceiptView> receipts(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="ALL") String state){return service.receipts(q,state);}
 @PostMapping("/receipts") public ReceiptView receive(@Valid @RequestBody Arrival request){return service.receive(request);}
 @PatchMapping("/receipts/{id}/match") public ReceiptView match(@PathVariable long id,@Valid @RequestBody Match request){return service.match(id,request);}
 @PatchMapping("/receipts/{id}/unmatch") public ReceiptView unmatch(@PathVariable long id,@Valid @RequestBody Version request){return service.unmatch(id,request.version());}
 @PatchMapping("/receipts/{id}/dispatch") public ReceiptView dispatch(@PathVariable long id,@Valid @RequestBody Version request){return service.dispatch(id,request.version());}
}
