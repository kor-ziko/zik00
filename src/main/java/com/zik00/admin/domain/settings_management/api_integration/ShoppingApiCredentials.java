package com.zik00.admin.domain.settings_management.api_integration;

import java.util.Map;

public record ShoppingApiCredentials(ShoppingApiProvider provider, Map<String, String> fields) {
    public ShoppingApiCredentials { fields = Map.copyOf(fields); }
    public String value(String key) { return fields.getOrDefault(key, ""); }
    @Override public String toString() { return "ShoppingApiCredentials[provider=" + provider + ", fields=REDACTED]"; }
}
