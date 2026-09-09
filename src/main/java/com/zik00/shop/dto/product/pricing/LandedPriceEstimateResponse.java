package com.zik00.shop.dto.product.pricing;

import java.math.BigDecimal;
import java.util.List;

public record LandedPriceEstimateResponse(
        long sourceProductPrice,
        String sourceCurrency,
        BigDecimal operatingExchangeRate,
        long convertedProductPrice,
        long convertedLocalDistributionFee,
        long agencyFee,
        long payableNow,
        String internationalShippingStatus,
        Integer productWeightGrams,
        int packagingWeightGrams,
        boolean weightEstimated,
        int estimatedWeightMinGrams,
        int estimatedWeightMaxGrams,
        long estimatedInternationalShippingMin,
        long estimatedInternationalShippingMax,
        long estimatedInternationalShippingFee,
        Long estimatedTotalCostMin,
        Long estimatedTotalCostMax,
        String shippingEstimationBasis,
        List<String> notices
) {
}
