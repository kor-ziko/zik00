package com.zik00.admin.dto.agency_management.order_products;

import jakarta.validation.constraints.Size;

public record TrackingNumberUpdateRequest(
        @Size(max = 100, message = "운송장 번호는 100자 이하로 입력해 주세요.") String trackingNumber
) {
}
