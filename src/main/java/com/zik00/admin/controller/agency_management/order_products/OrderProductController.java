package com.zik00.admin.controller.agency_management.order_products;
import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.service.agency_management.order_products.OrderProductService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/admin/agency-management/order-products")
public class OrderProductController {
 private final OrderProductService service;
 public OrderProductController(OrderProductService service){this.service=service;}
 @GetMapping public List<OrderProductResponse> findAll(@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="ALL")String type){return service.search(q,type);}
}
