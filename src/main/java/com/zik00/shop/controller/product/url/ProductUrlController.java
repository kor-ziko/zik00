package com.zik00.shop.controller.product.url;

import com.zik00.shop.dto.product.url.ProductUrlResolveResponse;
import com.zik00.shop.service.product.url.ProductUrlImportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/product-links")
public class ProductUrlController {
    private final ProductUrlImportService productUrlImportService;

    public ProductUrlController(ProductUrlImportService productUrlImportService) {
        this.productUrlImportService = productUrlImportService;
    }

    @GetMapping("/resolve")
    public ProductUrlResolveResponse resolve(@RequestParam String url) {
        return productUrlImportService.resolve(url);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, List<String>>> invalidUrl(IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, List<String>>> importFailed(IllegalStateException exception) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
    }

    private ResponseEntity<Map<String, List<String>>> error(HttpStatus status, String message) {
        String safeMessage = message == null || message.isBlank()
                ? "상품 정보를 가져오지 못했습니다." : message;
        return ResponseEntity.status(status).body(Map.of("messages", List.of(safeMessage)));
    }
}
