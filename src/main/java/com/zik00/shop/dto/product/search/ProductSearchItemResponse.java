package com.zik00.shop.dto.product.search;

public record ProductSearchItemResponse(
        String productId,
        String provider,
        String providerName,
        String name,
        String category,
        String brand,
        long price,
        Long originalPrice,
        String currency,
        String imageUrl,
        String sourceUrl,
        Integer weightGrams
) {
}
