package com.zik00.shop.repository.search;

import com.zik00.shop.domain.search.DiscoveredProduct;
import com.zik00.shop.dto.product.ProductDetailResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class DiscoveredProductCacheRepository {
    private static final Logger log = LoggerFactory.getLogger(DiscoveredProductCacheRepository.class);
    private static final String PRODUCT_PREFIX = "shop:product-discovery:product:v2:";
    private static final String DETAIL_PREFIX = "shop:product-discovery:detail:v25:";
    private static final String DETAIL_BACKUP_PREFIX = "shop:product-discovery:detail-backup:v1:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Duration detailTtl;
    private final Duration detailBackupTtl;
    private final ConcurrentHashMap<String, MemoryCacheEntry> memoryFallback = new ConcurrentHashMap<>();

    public DiscoveredProductCacheRepository(
            StringRedisTemplate redisTemplate,
            @Value("${shop.product-discovery.detail-cache-ttl:P1D}") Duration detailTtl,
            @Value("${shop.product-discovery.detail-backup-cache-ttl:P90D}") Duration detailBackupTtl
    ) {
        this.redisTemplate = redisTemplate;
        this.detailTtl = detailTtl;
        this.detailBackupTtl = detailBackupTtl;
    }

    public Optional<DiscoveredProduct> findProduct(String productId) {
        return read(PRODUCT_PREFIX + productId, DiscoveredProduct.class);
    }

    public void saveProduct(DiscoveredProduct product) {
        write(PRODUCT_PREFIX + product.productId(), product, detailTtl);
    }

    public Optional<ProductDetailResponse> findDetail(String productId) {
        return read(DETAIL_PREFIX + productId, ProductDetailResponse.class);
    }

    public Optional<ProductDetailResponse> findBackupDetail(String productId) {
        return read(DETAIL_BACKUP_PREFIX + productId, ProductDetailResponse.class);
    }

    public void saveDetail(ProductDetailResponse detail) {
        write(DETAIL_PREFIX + detail.id(), detail, detailTtl);
        write(DETAIL_BACKUP_PREFIX + detail.id(), detail, detailBackupTtl);
    }

    private <T> Optional<T> read(String key, Class<T> type) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) value = readMemoryFallback(key);
            return value == null ? Optional.empty() : Optional.of(objectMapper.readValue(value, type));
        } catch (Exception exception) {
            log.warn("상품 캐시를 읽지 못했습니다: {}", key, exception);
            return Optional.empty();
        }
    }

    private void write(String key, Object value, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(value);
            memoryFallback.put(key, new MemoryCacheEntry(json, Instant.now().plus(ttl)));
            redisTemplate.opsForValue().set(key, json, ttl);
        } catch (Exception exception) {
            log.warn("상품 캐시를 Redis에 저장하지 못해 메모리 캐시만 사용합니다: {}", key, exception);
        }
    }

    private String readMemoryFallback(String key) {
        MemoryCacheEntry entry = memoryFallback.get(key);
        if (entry == null) return null;
        if (entry.expiresAt().isAfter(Instant.now())) return entry.json();
        memoryFallback.remove(key, entry);
        return null;
    }

    private record MemoryCacheEntry(String json, Instant expiresAt) {
    }
}
