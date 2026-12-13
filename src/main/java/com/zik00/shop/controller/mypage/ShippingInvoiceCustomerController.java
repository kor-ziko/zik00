package com.zik00.shop.controller.mypage;
import com.zik00.admin.domain.agency_management.shipping.ShippingInvoice;
import com.zik00.admin.service.agency_management.shipping.ShippingInvoiceService;
import com.zik00.shop.service.payment.ShippingPaymentService;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mypage/shipping-invoices")
public class ShippingInvoiceCustomerController {
 public record Prepare(@Pattern(regexp="[A-Z]{2}") String countryCode){}
 private final ShippingInvoiceService invoices;private final ShippingPaymentService payment;private final AuthenticatedUserService auth;
 public ShippingInvoiceCustomerController(ShippingInvoiceService invoices,ShippingPaymentService payment,AuthenticatedUserService auth){this.invoices=invoices;this.payment=payment;this.auth=auth;}
 @GetMapping public List<ShippingInvoice> all(){return invoices.member(auth.getCurrentUser().getMemberId());}
 @PostMapping("/{id}/payment") public ShippingPaymentService.Prepared payment(@PathVariable long id,@Valid @RequestBody Prepare request){return payment.prepare(id,request.countryCode()==null?"KR":request.countryCode());}
}
