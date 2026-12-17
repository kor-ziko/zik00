package com.zik00.shop.controller.discovery;
import com.zik00.shop.service.integrations.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
public class DiscoveryCapabilitiesController {
 private final IntegrationProperties settings;
 @org.springframework.beans.factory.annotation.Autowired private ShoppingMallSearch shopping;
 public DiscoveryCapabilitiesController(IntegrationProperties settings){this.settings=settings;}
 @GetMapping("/api/discovery/capabilities") public Map<String,Object> capabilities(){return Map.of("ai",settings.aiConfigured(),"liveSearch",settings.searchConfigured()||shopping.configured(),"rendering",settings.renderingConfigured(),"tracking",settings.trackingConfigured(),"lineSupportUrl",settings.supportUrl(),"automaticPurchase",false);}
}
