package com.zik00.admin.dto.agency_management.order_products;

import jakarta.validation.constraints.NotBlank;

public record OrderStatusUpdateRequest(@NotBlank String orderStatus) {
}
