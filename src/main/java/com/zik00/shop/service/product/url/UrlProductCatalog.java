package com.zik00.shop.service.product.url;

import com.zik00.shop.domain.search.DiscoveredProduct;
import com.zik00.shop.dto.product.ProductDetailResponse;

import java.util.Optional;

public interface UrlProductCatalog {
    Optional<DiscoveredProduct> findProduct(String productId);
    void saveProduct(DiscoveredProduct product);
    Optional<ProductDetailResponse> findDetail(String productId);
    default Optional<ProductDetailResponse> findBackupDetail(String productId) {
        return Optional.empty();
    }
    void saveDetail(ProductDetailResponse detail);

    static UrlProductCatalog disabled() {
        return new UrlProductCatalog() {
            public Optional<DiscoveredProduct> findProduct(String productId) { return Optional.empty(); }
            public void saveProduct(DiscoveredProduct product) { }
            public Optional<ProductDetailResponse> findDetail(String productId) { return Optional.empty(); }
            public Optional<ProductDetailResponse> findBackupDetail(String productId) { return Optional.empty(); }
            public void saveDetail(ProductDetailResponse detail) { }
        };
    }
}
