package com.zik00.admin.controller.settings_management.api_integration;

import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiProvider;
import com.zik00.admin.dto.settings_management.api_integration.ShoppingApiIntegrationRequest;
import com.zik00.admin.dto.settings_management.api_integration.ShoppingApiIntegrationResponse;
import com.zik00.admin.service.settings_management.api_integration.ShoppingApiIntegrationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings-management/shopping-api-integrations")
public class ShoppingApiIntegrationController {
    private final ShoppingApiIntegrationService service;

    public ShoppingApiIntegrationController(ShoppingApiIntegrationService service) { this.service = service; }

    @GetMapping
    public List<ShoppingApiIntegrationResponse> findAll() { return service.findAll(); }

    @GetMapping("/{provider}/search")
    public com.zik00.shop.service.product.search.ShoppingApiClient.SearchResult search(
            @PathVariable ShoppingApiProvider provider,
            @org.springframework.web.bind.annotation.RequestParam String q,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue="1") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue="10") int pageSize,
            @org.springframework.web.bind.annotation.RequestParam(required=false) String cursor) {
        return service.search(provider, q, page, pageSize, cursor);
    }

    @PutMapping("/{provider}")
    public ShoppingApiIntegrationResponse save(@PathVariable ShoppingApiProvider provider,
                                               @Valid @RequestBody ShoppingApiIntegrationRequest request) {
        return service.save(provider, request);
    }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> integrationError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message",
                exception.getReason() == null ? "API 연동 설정을 처리하지 못했습니다." : exception.getReason()));
    }
}
