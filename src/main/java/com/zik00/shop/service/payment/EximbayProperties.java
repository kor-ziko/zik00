package com.zik00.shop.service.payment;

import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EximbayProperties {
    private final boolean enabled;
    private final String mode;
    private final String mid;
    private final String apiKey;
    private final String callbackBaseUrl;
    private final String clientBaseUrl;
    private final List<EximbayPaymentMethod> paymentMethods;
    private final boolean testSimulationEnabled;

    public EximbayProperties(
            @Value("${shop.payment.eximbay.enabled:false}") boolean enabled,
            @Value("${shop.payment.eximbay.mode:test}") String mode,
            @Value("${shop.payment.eximbay.mid:}") String mid,
            @Value("${shop.payment.eximbay.api-key:}") String apiKey,
            @Value("${shop.payment.eximbay.callback-base-url:}") String callbackBaseUrl,
            @Value("${shop.payment.eximbay.client-base-url:http://localhost:5174}") String clientBaseUrl,
            @Value("${shop.payment.eximbay.payment-methods:P000}") String paymentMethods,
            @Value("${shop.payment.eximbay.test-simulation-enabled:false}") boolean testSimulationEnabled
    ) {
        this.enabled = enabled;
        this.mode = clean(mode).toLowerCase(Locale.ROOT);
        this.mid = clean(mid);
        this.apiKey = clean(apiKey);
        this.callbackBaseUrl = withoutTrailingSlash(callbackBaseUrl);
        this.clientBaseUrl = withoutTrailingSlash(clientBaseUrl);
        this.paymentMethods = parsePaymentMethods(paymentMethods);
        this.testSimulationEnabled = testSimulationEnabled;
    }

    public boolean configured() {
        String expectedKeyPrefix = isTest() ? "test_" : "live_";
        return enabled && (isTest() || "live".equals(mode)) && !mid.isBlank()
                && apiKey.startsWith(expectedKeyPrefix) && isHttps(callbackBaseUrl)
                && isHttp(clientBaseUrl) && !paymentMethods.isEmpty();
    }

    public boolean isTest() { return "test".equals(mode); }
    public boolean testSimulationEnabled() { return isTest() && testSimulationEnabled; }
    public String mid() { return mid; }
    public String apiKey() { return apiKey; }
    public String callbackBaseUrl() { return callbackBaseUrl; }
    public String clientBaseUrl() { return clientBaseUrl; }
    public List<EximbayPaymentMethod> paymentMethods() { return paymentMethods; }
    public String apiBaseUrl() { return isTest() ? "https://api-test.eximbay.com" : "https://api.eximbay.com"; }
    public String sdkUrl() { return apiBaseUrl() + "/v2/javascriptSDK.js"; }

    private static List<EximbayPaymentMethod> parsePaymentMethods(String value) {
        LinkedHashSet<EximbayPaymentMethod> methods = new LinkedHashSet<>();
        Arrays.stream(clean(value).split(","))
                .map(EximbayPaymentMethod::fromCode)
                .flatMap(Optional::stream)
                .forEach(methods::add);
        return List.copyOf(methods);
    }

    private static boolean isHttps(String value) { return hasScheme(value, "https"); }
    private static boolean isHttp(String value) { return hasScheme(value, "http") || hasScheme(value, "https"); }

    private static boolean hasScheme(String value, String scheme) {
        try {
            return scheme.equalsIgnoreCase(URI.create(value).getScheme());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static String clean(String value) { return value == null ? "" : value.strip(); }

    private static String withoutTrailingSlash(String value) {
        String cleaned = clean(value);
        while (cleaned.endsWith("/")) cleaned = cleaned.substring(0, cleaned.length() - 1);
        return cleaned;
    }
}
