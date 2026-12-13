package com.zik00.admin.dto.settings_management.api_integration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record ShoppingApiIntegrationRequest(
        @NotNull @Size(max = 40) Map<@Size(max = 40) String, @Size(max = 2000) String> credentials,
        boolean active
) {
    @Override public String toString() { return "ShoppingApiIntegrationRequest[credentials=REDACTED, active=" + active + "]"; }
}
