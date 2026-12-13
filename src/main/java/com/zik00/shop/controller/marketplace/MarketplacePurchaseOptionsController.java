package com.zik00.shop.controller.marketplace;
import com.zik00.shop.service.marketplace.MarketplacePurchaseOptionsService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/products/marketplaces")
public class MarketplacePurchaseOptionsController {
 private final MarketplacePurchaseOptionsService service;
 public MarketplacePurchaseOptionsController(MarketplacePurchaseOptionsService service){this.service=service;}
 @GetMapping("/support")public MarketplacePurchaseOptionsService.Support support(){return service.support();}
 @GetMapping("/purchase-options")public MarketplacePurchaseOptionsService.Options options(){return service.options();}
}
