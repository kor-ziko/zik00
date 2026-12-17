package com.zik00.shop.service.product;

import com.zik00.shop.dto.product.ProductDetailResponse;
import com.zik00.shop.repository.search.KreamProductCatalogRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductDetailServiceTest {
    @org.junit.jupiter.api.io.TempDir java.nio.file.Path temp;
    private KreamProductCatalogRepository repository;
    private ProductDetailService service;

    @org.junit.jupiter.api.BeforeEach
    void fixture() throws java.io.IOException {
        var file = temp.resolve("catalog.json");
        java.nio.file.Files.writeString(file, """
            [{"productId":"TEST-1","name":"Test bag","price":10000,"currency":"KRW",
              "sourceUrl":"https://kream.co.kr/products/1","thumbnailUrl":"https://example.com/bag.jpg",
              "images":["https://example.com/bag.jpg"]}]
            """);
        repository = new KreamProductCatalogRepository(file.toString());
        service = new ProductDetailService(repository);
    }

    @Test void missingCatalogIsAnEmptyCatalog() {
        assertTrue(new KreamProductCatalogRepository(temp.resolve("missing.json").toString()).findAll().isEmpty());
    }

    @Test
    void findsAProductWithItsDetailData() {
        String productId = repository.findAll().getFirst().productId();

        ProductDetailResponse product = service.findById(productId).orElseThrow();

        assertEquals(productId, product.id());
        assertFalse(product.name().isBlank());
        assertFalse(product.images().isEmpty());
        assertTrue(product.image().startsWith("/api/product-images/proxy"));
    }

    @Test
    void returnsEmptyForAnUnknownProduct() {
        assertTrue(service.findById("KREAM-NOT-FOUND").isEmpty());
    }
}
