package com.zik00.shop.domain.search;

import java.util.List;
import java.util.Map;

public record DiscoveredProduct(
        String productId,
        String name,
        String category,
        String brand,
        long price,
        Long originalPrice,
        String currency,
        String sourceUrl,
        String imageUrl,
        Double rating,
        int reviewCount,
        String source,
        String description,
        Map<String, List<String>> options
) {
}
