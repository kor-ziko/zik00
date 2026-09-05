package com.zik00.shop.service.product.url;

import com.zik00.shop.domain.search.DiscoveredProduct;
import com.zik00.shop.dto.product.ProductDetailResponse;
import com.zik00.shop.repository.search.DiscoveredProductCacheRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RedisUrlProductCatalog implements UrlProductCatalog {
    private final DiscoveredProductCacheRepository cacheRepository;

    public RedisUrlProductCatalog(DiscoveredProductCacheRepository cacheRepository) {
        this.cacheRepository = cacheRepository;
    }

    @Override
    public Optional<DiscoveredProduct> findProduct(String productId) {
        return cacheRepository.findProduct(productId);
    }

    @Override
    public void saveProduct(DiscoveredProduct product) {
        cacheRepository.saveProduct(product);
    }

    @Override
    public Optional<ProductDetailResponse> findDetail(String productId) {
        return cacheRepository.findDetail(productId);
    }

    @Override
    public Optional<ProductDetailResponse> findBackupDetail(String productId) {
        return cacheRepository.findBackupDetail(productId);
    }

    @Override
    public void saveDetail(ProductDetailResponse detail) {
        cacheRepository.saveDetail(detail);
    }
}
