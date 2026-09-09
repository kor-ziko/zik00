package com.zik00.admin.dto.agency_management.order_products;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ActualWeightUpdateRequest(@Min(1) @Max(30_000) int actualPackedWeightGrams) {
}
