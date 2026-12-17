package com.zik00.shop.service.payment;

import com.zik00.shop.dto.payment.PaymentMethodResponse;
import com.zik00.shop.dto.payment.PaymentStartResponse;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class EximbayGateway {
    private static final Duration TIMEOUT = Duration.ofSeconds(8);

    private final EximbayProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public EximbayGateway(EximbayProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(TIMEOUT);
        requestFactory.setReadTimeout(TIMEOUT);
        this.restClient = RestClient.builder()
                .baseUrl(properties.apiBaseUrl())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, basicAuthorization(properties.apiKey()))
                .build();
    }

    public boolean configured() { return properties.configured(); }
    public boolean testMode() { return properties.isTest(); }
    public boolean sandbox() { return properties.isTest(); }

    public boolean testSimulationEnabled() { return properties.testSimulationEnabled(); }

    public List<PaymentMethodResponse> paymentMethods() {
        return properties.paymentMethods().stream()
                .map(method -> new PaymentMethodResponse(method.code(), method.label(), method.description()))
                .toList();
    }

    public List<PaymentMethodResponse> supportedPaymentMethods() {
        return Arrays.stream(EximbayPaymentMethod.values())
                .map(method -> new PaymentMethodResponse(method.code(), method.label(), method.description()))
                .toList();
    }

    public PaymentStartResponse createRequest(
            PendingPaymentStore.PendingPayment pending,
            String requestedPaymentMethod,
            String buyerName,
            String buyerEmail
    ) {
        if (!configured()) throw bad("엑심베이 결제 설정이 완료되지 않았습니다.");
        EximbayPaymentMethod method = EximbayPaymentMethod.fromCode(requestedPaymentMethod)
                .orElseThrow(() -> bad("사용할 수 없는 결제수단입니다."));
        if (clean(buyerEmail).isBlank()) throw bad("결제에 사용할 이메일을 회원정보에 등록해주세요.");

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("payment", Map.of(
                "transaction_type", "PAYMENT",
                "order_id", pending.paymentId(),
                "currency", pending.currency(),
                "amount", String.valueOf(pending.totalAmount()),
                "lang", paymentLanguage(pending.countryCode()),
                "payment_method", method.code()
        ));
        request.put("merchant", Map.of("mid", properties.mid()));
        request.put("buyer", Map.of(
                "name", fallback(clean(buyerName), "member" + pending.memberId()),
                "email", clean(buyerEmail)
        ));
        request.put("url", Map.of(
                "return_url", endpoint("/api/payment/eximbay/return"),
                "status_url", endpoint("/api/payment/eximbay/status")
        ));
        request.put("settings", Map.of("display_type", "R", "autoclose", "Y"));

        JsonNode ready = post("/v1/payments/ready", request);
        if (!"0000".equals(ready.path("rescode").asString()) || ready.path("fgkey").asString().isBlank()) {
            throw bad("엑심베이 결제 준비에 실패했습니다: " + ready.path("resmsg").asString("Unknown error"));
        }
        request.put("fgkey", ready.path("fgkey").asString());
        return new PaymentStartResponse(properties.sdkUrl(), request);
    }

    public Result verify(String rawParameters) {
        if (!configured()) throw bad("엑심베이 결제 설정이 완료되지 않았습니다.");
        if (rawParameters == null || rawParameters.isBlank()) throw bad("엑심베이 결제 결과가 비어 있습니다.");
        JsonNode verification = post("/v1/payments/verify", Map.of("data", rawParameters));
        if (!"0000".equals(verification.path("rescode").asString())) {
            throw bad("엑심베이 결제 결과 검증에 실패했습니다.");
        }

        Map<String, String> fields = parseQuery(rawParameters);
        long amount;
        try {
            amount = new BigDecimal(fields.getOrDefault("amount", "")).longValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw bad("엑심베이 결제 금액이 올바르지 않습니다.");
        }
        PaymentState state = "0000".equals(fields.get("rescode")) ? PaymentState.PAID : PaymentState.FAILED;
        return new Result(
                fields.getOrDefault("order_id", ""), amount,
                fields.getOrDefault("currency", ""), state,
                fields.getOrDefault("resmsg", "")
        );
    }

    public String clientResultUrl(String paymentId, PaymentState state, String message) {
        return properties.clientBaseUrl() + "/checkout/complete?paymentId=" + url(paymentId)
                + "&status=" + state.name().toLowerCase(Locale.ROOT)
                + (message == null || message.isBlank() ? "" : "&message=" + url(message));
    }

    public String refund(String orderId, String currency, long originalAmount, long amount, String refundId) {
        if (!configured() || sandbox()) throw bad("운영 엑심베이 설정이 필요합니다.");
        var payment = Map.of("order_id", orderId, "currency", currency, "amount", Long.toString(originalAmount), "lang", "EN");
        var lookup = post("/v1/payments/retrieve", Map.of("mid", properties.mid(), "key_field", "order_id", "payment", payment));
        var original = lookup.path("payment");
        String transactionId = original.path("transaction_id").asString("");
        if (!"0000".equals(lookup.path("rescode").asString()) || !orderId.equals(original.path("order_id").asString())
                || !currency.equals(original.path("currency").asString()) || !matchesAmount(original.path("amount"), originalAmount)
                || !transactionId.matches("[A-Za-z0-9_-]{1,100}")) throw bad("원 결제 승인을 확인할 수 없습니다.");

        var previous = post("/v1/payments/retrieve", Map.of("mid", properties.mid(), "key_field", "refund_id",
                "payment", Map.of("order_id", orderId, "currency", currency, "amount", Long.toString(originalAmount),
                        "lang", "EN", "transaction_id", transactionId, "refund_id", refundId)));
        if ("0000".equals(previous.path("rescode").asString())) {
            return verifiedRefund(previous, orderId, currency, amount, refundId);
        }
        String balance = original.path("balance").asString("");
        try {
            if (new BigDecimal(balance).compareTo(BigDecimal.valueOf(amount)) < 0) throw bad("PG 환불 가능 잔액이 부족합니다.");
        } catch (NumberFormatException invalid) {
            throw bad("PG 환불 가능 잔액을 확인할 수 없습니다.");
        }
        var response = post("/v1/payments/" + transactionId + "/cancel", Map.of("mid", properties.mid(),
                "payment", Map.of("order_id", orderId, "currency", currency, "amount", Long.toString(originalAmount), "balance", balance, "lang", "EN"),
                "refund", Map.of("refund_type", amount == originalAmount ? "F" : "P", "refund_amount", Long.toString(amount),
                        "refund_id", refundId, "reason", "Order adjustment")));
        return verifiedRefund(response, orderId, currency, amount, refundId);
    }

    private String verifiedRefund(JsonNode response, String orderId, String currency, long amount, String refundId) {
        var refund = response.path("refund");
        var payment = response.path("payment");
        String reference = refund.path("refund_transaction_id").asString("");
        if (!"0000".equals(response.path("rescode").asString()) || !refundId.equals(refund.path("refund_id").asString())
                || !matchesAmount(refund.path("refund_amount"), amount) || !orderId.equals(payment.path("order_id").asString())
                || !currency.equals(payment.path("currency").asString()) || !reference.matches("[A-Za-z0-9_-]{1,100}"))
            throw bad("PG 환불 결과를 확인하지 못했습니다. 같은 환불 건에서 결과를 다시 확인해 주세요.");
        return "PG:" + reference;
    }

    private boolean matchesAmount(JsonNode value, long amount) {
        try { return new BigDecimal(value.asString("")).compareTo(BigDecimal.valueOf(amount)) == 0; }
        catch (NumberFormatException invalid) { return false; }
    }

    private JsonNode post(String path, Object body) {
        try {
            String response = restClient.post().uri(properties.apiBaseUrl()+path).headers(headers->headers.set(HttpHeaders.AUTHORIZATION,basicAuthorization(properties.apiKey()))).body(body).retrieve().body(String.class);
            return objectMapper.readTree(response == null ? "{}" : response);
        } catch (RestClientException | JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "엑심베이 서버에 연결하지 못했습니다.", exception);
        }
    }

    private String endpoint(String path) { return properties.callbackBaseUrl() + path; }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            String name = separator < 0 ? pair : pair.substring(0, separator);
            String value = separator < 0 ? "" : pair.substring(separator + 1);
            fields.put(decode(name), decode(value));
        }
        return fields;
    }

    private static String basicAuthorization(String apiKey) {
        return "Basic " + Base64.getEncoder().encodeToString((clean(apiKey) + ":").getBytes(StandardCharsets.UTF_8));
    }

    static String paymentLanguage(String countryCode) {
        if ("KR".equalsIgnoreCase(countryCode)) return "KR";
        if (countryCode == null || "JP".equalsIgnoreCase(countryCode)) return "JP";
        return "EN";
    }

    private static String decode(String value) { return URLDecoder.decode(value, StandardCharsets.UTF_8); }
    private static String url(String value) { return java.net.URLEncoder.encode(clean(value), StandardCharsets.UTF_8); }
    private static String clean(String value) { return value == null ? "" : value.strip(); }
    private static String fallback(String value, String fallback) { return value.isBlank() ? fallback : value; }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public record Result(String paymentId, long amount, String currency, PaymentState state, String message) {}
    public enum PaymentState { PAID, FAILED }
}
