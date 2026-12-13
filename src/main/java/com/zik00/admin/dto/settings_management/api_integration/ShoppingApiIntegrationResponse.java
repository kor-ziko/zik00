package com.zik00.admin.dto.settings_management.api_integration;

import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiProvider.CredentialField;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ShoppingApiIntegrationResponse(
        String provider, String providerName, String authenticationType, String applicationUrl,
        boolean credentialConfigured, boolean active, LocalDateTime verifiedAt,
        boolean supported, String description, List<CredentialField> credentialFields,
        List<String> configuredFields, Map<String, String> values, String connectionMode
) { }
