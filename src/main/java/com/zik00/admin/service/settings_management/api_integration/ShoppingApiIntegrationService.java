package com.zik00.admin.service.settings_management.api_integration;

import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiCredentials;
import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiProvider;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.dto.settings_management.api_integration.ShoppingApiIntegrationRequest;
import com.zik00.admin.dto.settings_management.api_integration.ShoppingApiIntegrationResponse;
import com.zik00.admin.repository.settings_management.api_integration.ShoppingApiIntegrationRepository;
import com.zik00.shop.service.product.search.ShoppingApiClient;
import com.zik00.shop.service.security.PiiEncryptionService;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@Transactional(readOnly = true)
public class ShoppingApiIntegrationService {
    private static final String TYPE = "SHOPPING_API";
    private final ShoppingApiIntegrationRepository repository;
    private final PiiEncryptionService encryptionService;
    private final ShoppingApiClient client;
    private final ObjectMapper objectMapper;

    public ShoppingApiIntegrationService(ShoppingApiIntegrationRepository repository,
                                         PiiEncryptionService encryptionService,
                                         ShoppingApiClient client, ObjectMapper objectMapper) {
        this.repository = repository;
        this.encryptionService = encryptionService;
        this.client = client;
        this.objectMapper = objectMapper;
    }

    public List<ShoppingApiIntegrationResponse> findAll() {
        Map<String, SettingEntry> saved = new LinkedHashMap<>();
        repository.findByTypeOrderByDisplayOrderAscIdAsc(TYPE).forEach(item -> saved.put(item.getCode(), item));
        return Arrays.stream(ShoppingApiProvider.values()).map(provider -> response(provider, saved.get(provider.name()))).toList();
    }

    public List<ShoppingApiCredentials> activeCredentials() {
        // Ignore settings for providers no longer offered by this installation.
        return repository.findByTypeOrderByDisplayOrderAscIdAsc(TYPE).stream().filter(SettingEntry::isActive)
                .filter(item -> Arrays.stream(ShoppingApiProvider.values())
                        .anyMatch(provider -> provider.supported() && provider.name().equals(item.getCode())))
                .map(item -> new ShoppingApiCredentials(ShoppingApiProvider.valueOf(item.getCode()), plainFields(fields(item))))
                .filter(credentials -> complete(credentials.provider(), credentials.fields())).toList();
    }

    public ShoppingApiClient.SearchResult search(ShoppingApiProvider provider, String query, int page, int pageSize, String cursor) {
        if (query == null || query.isBlank() || query.length() > 100 || page < 1 || pageSize < 1 || pageSize > 30
                || cursor != null && cursor.length() > 2000) throw bad("검색어와 페이지 값을 확인해 주세요.");
        ShoppingApiCredentials credentials = activeCredentials().stream().filter(item -> item.provider() == provider)
                .findFirst().orElseThrow(() -> bad("인증·조회 조건을 저장하고 연결 확인을 통과한 API만 검색할 수 있습니다."));
        try { return client.search(credentials, query, page, pageSize, cursor); }
        catch (RuntimeException failure) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "상품 API 요청에 실패했습니다. 인증 만료·조회 권한·요청 및 응답 명세를 확인해 주세요."); }
    }

    @Transactional
    public ShoppingApiIntegrationResponse save(ShoppingApiProvider provider, ShoppingApiIntegrationRequest request) {
        if (!provider.supported()) throw bad(provider.description());
        if (request.credentials() == null) throw bad("인증 정보를 입력해주세요.");
        for (String key : request.credentials().keySet()) {
            if (provider.credentialFields().stream().noneMatch(field -> field.key().equals(key)))
                throw bad("지원하지 않는 인증 항목입니다.");
        }
        SettingEntry existing = repository.findByTypeAndCode(TYPE, provider.name()).orElse(null);
        Map<String, String> stored = existing == null ? Map.of() : fields(existing);
        Map<String, String> encrypted = new LinkedHashMap<>();
        Map<String, String> plain = new LinkedHashMap<>();
        boolean changed = false;
        for (var field : provider.credentialFields()) {
            String supplied = clean(request.credentials().get(field.key()));
            String previous = stored.getOrDefault(field.key(), "");
            String value = supplied.isBlank() ? encryptionService.decrypt(previous) : supplied;
            plain.put(field.key(), value);
            encrypted.put(field.key(), supplied.isBlank() ? previous : encryptionService.encrypt(supplied));
            changed |= !supplied.isBlank() && !supplied.equals(encryptionService.decrypt(previous));
        }
        validate(provider, plain);
        LocalDateTime verifiedAt = existing == null || changed ? null : date(stored.getOrDefault("verifiedAt", ""));
        if (request.active()) {
            for (var field : provider.credentialFields()) {
                if (field.required() && plain.get(field.key()).isBlank()) throw bad(field.label() + "를 입력해주세요.");
            }
            try {
                client.verify(new ShoppingApiCredentials(provider, plain));
                verifiedAt = LocalDateTime.now();
            } catch (RuntimeException exception) {
                // Do not attach upstream exceptions: URLs and bodies may contain credentials.
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        provider.label() + " API 연결에 실패했습니다. 인증 정보, 이용 권한, 요청 및 응답 명세를 확인해주세요.");
            }
        }
        encrypted.put("verifiedAt", verifiedAt == null ? "" : verifiedAt.toString());
        int order = provider.ordinal() + 1;
        if (existing == null) {
            existing = repository.save(new SettingEntry(TYPE, provider.name(), provider.label(), null,
                    json(encrypted), order, request.active()));
        } else existing.update(TYPE, provider.name(), provider.label(), null, json(encrypted), order, request.active());
        return response(provider, existing);
    }

    private void validate(ShoppingApiProvider provider, Map<String, String> plain) {
        try { client.validateConfiguration(new ShoppingApiCredentials(provider, plain)); }
        catch (RuntimeException invalid) { throw bad("API 주소·요청 방식·JSON 항목·응답 경로를 확인해 주세요."); }
    }
    private ShoppingApiIntegrationResponse response(ShoppingApiProvider provider, SettingEntry item) {
        Map<String, String> stored = item == null ? Map.of() : fields(item);
        List<String> configured = provider.credentialFields().stream()
                .filter(field -> !stored.getOrDefault(field.key(), "").isBlank()).map(field -> field.key()).toList();
        Map<String, String> visible = new LinkedHashMap<>();
        provider.credentialFields().stream().filter(field -> !field.secret()).forEach(field ->
                visible.put(field.key(), encryptionService.decrypt(stored.getOrDefault(field.key(), ""))));
        boolean complete = provider.supported() && provider.credentialFields().stream()
                .filter(field -> field.required()).allMatch(field -> configured.contains(field.key()));
        return new ShoppingApiIntegrationResponse(provider.name(), provider.label(), provider.authenticationType(),
                provider.applicationUrl(), complete, provider.supported() && item != null && item.isActive(),
                date(stored.getOrDefault("verifiedAt", "")), provider.supported(), provider.description(),
                provider.credentialFields(), configured, visible, provider.connectionMode());
    }

    private boolean complete(ShoppingApiProvider provider, Map<String, String> plain) {
        return provider.credentialFields().stream().filter(field -> field.required())
                .allMatch(field -> !plain.getOrDefault(field.key(), "").isBlank());
    }
    private Map<String, String> plainFields(Map<String, String> stored) {
        Map<String, String> plain = new LinkedHashMap<>();
        stored.forEach((key, value) -> { if (!"verifiedAt".equals(key)) plain.put(key, encryptionService.decrypt(value)); });
        return plain;
    }
    private Map<String, String> fields(SettingEntry item) {
        try {
            Map<?, ?> parsed = objectMapper.readValue(item.getFieldData(), Map.class);
            Map<String, String> result = new LinkedHashMap<>();
            parsed.forEach((key, value) -> result.put(String.valueOf(key), String.valueOf(value)));
            return result;
        } catch (JacksonException exception) { throw new IllegalStateException("쇼핑몰 API 설정을 읽을 수 없습니다.", exception); }
    }
    private String json(Map<String, String> values) {
        try { return objectMapper.writeValueAsString(values); }
        catch (JacksonException exception) { throw new IllegalStateException("쇼핑몰 API 설정을 저장할 수 없습니다.", exception); }
    }
    private String clean(String value) { return value == null ? "" : value.trim(); }
    private LocalDateTime date(String value) {
        try { return value.isBlank() ? null : LocalDateTime.parse(value); }
        catch (RuntimeException ignored) { return null; }
    }
    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
