package com.zik00.shop;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ShopApplicationTests {
    @Autowired ApplicationContext context;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;

    @Test
    void contextLoads() {
    }

    @Test void removedShoppingApiConnectorsHaveNoBeansOrRoutes() {
        assertThat(context.getBeanDefinitionNames()).noneMatch(name -> name.toLowerCase(java.util.Locale.ROOT).contains("shoppingapi"));
        assertThat(mappings.getHandlerMethods().keySet().stream().flatMap(mapping -> mapping.getPatternValues().stream()).toList())
            .noneMatch(path -> path.contains("api-integrations") || path.contains("shopping-api"));
    }
    @Test void fulfillmentCannotBeBypassedWithLegacyStatusOrPaymentFlags() {
        assertThat(mappings.getHandlerMethods().keySet().stream().flatMap(mapping -> mapping.getPatternValues().stream()).toList())
            .noneMatch(path -> path.equals("/api/admin/agency-management/order-products/{purchaseId}/status")
                || path.equals("/api/admin/agency-management/order-products/{purchaseId}/actual-weight")
                || path.equals("/api/admin/agency-management/order-products/{purchaseId}/extra-payment-paid")
                || path.equals("/api/admin/agency-management/order-products/{purchaseId}/tracking-number"));
    }

    @Test
    void removedPurchaseAutomationHasNoBeansOrHttpRoutes() {
        assertThat(context.getBeanDefinitionNames()).noneMatch(name -> {
            String normalized = name.toLowerCase(java.util.Locale.ROOT);
            return normalized.contains("storepurchase") || normalized.contains("automaticpurchase")
                    || normalized.contains("amazonordering") || normalized.contains("amazonbusinesspurchase");
        });
        assertThat(mappings.getHandlerMethods().keySet().stream()
                .flatMap(mapping -> mapping.getPatternValues().stream()).toList())
                .noneMatch(path -> path.contains("/automatic-purchases"));
    }

}
