package com.zik00.admin.controller.agency_management.shipping;
import com.zik00.admin.domain.agency_management.shipping.ShippingInvoice;
import com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/agency-management/shipping-invoices")
public class ShippingInvoiceController {
 private final ShippingInvoiceService service;
 public ShippingInvoiceController(ShippingInvoiceService service){this.service=service;}
 @GetMapping public List<ShippingInvoice> all(){return service.all();}
 @PostMapping public ShippingInvoice publish(@Valid @RequestBody ShippingInvoiceService.Publish request){return service.publish(request);}
}
