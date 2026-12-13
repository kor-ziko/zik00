package com.zik00.shop.controller.mypage;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.service.mypage.WarehouseOrderService;
import com.zik00.shop.dto.mypage.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/mypage/warehouse-orders")
public class WarehouseOrderController{
 private final WarehouseOrderService service;
 public WarehouseOrderController(WarehouseOrderService service){this.service=service;}
 @GetMapping public List<WarehouseOrder> mine(){return service.mine();}
 @GetMapping("/storage") public List<WarehouseStorageResponse> storage(){return service.storage();}
 @PostMapping public WarehouseOrder create(@Valid @RequestBody WarehouseOrderRequest r){return service.create(r);}
 @PatchMapping("/{id}/references") public WarehouseOrder update(@PathVariable long id,@Valid @RequestBody WarehouseReferenceRequest r){return service.update(id,r);}
}
