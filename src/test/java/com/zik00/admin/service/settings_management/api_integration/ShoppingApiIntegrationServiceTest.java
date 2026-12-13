package com.zik00.admin.service.settings_management.api_integration;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.zik00.admin.domain.settings_management.api_integration.ShoppingApiProvider;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.dto.settings_management.api_integration.ShoppingApiIntegrationRequest;
import com.zik00.admin.repository.settings_management.api_integration.ShoppingApiIntegrationRepository;
import com.zik00.shop.service.product.search.ShoppingApiClient;
import com.zik00.shop.service.security.PiiEncryptionService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class ShoppingApiIntegrationServiceTest {
    @Test void allTenProvidersCanBeSavedAsInactiveDraftsBeforeCredentialsAreIssued() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        for (ShoppingApiProvider provider : ShoppingApiProvider.values()) {
            var result = service.save(provider, new ShoppingApiIntegrationRequest(Map.of(), false));
            assertThat(result.active()).isFalse();
            assertThat(result.credentialConfigured()).isFalse();
            assertThat(result.verifiedAt()).isNull();
        }
        verify(client, never()).verify(any());
    }
    // Public deterministic test fixture; never used as a runtime credential.
    private static String testEncryptionKey(){return "v1:"+java.util.Base64.getEncoder().encodeToString(new byte[32]);}

    private final ShoppingApiIntegrationRepository repository = mock(ShoppingApiIntegrationRepository.class);
    private final PiiEncryptionService encryption = new PiiEncryptionService("v1", testEncryptionKey());
    private final ShoppingApiClient client = mock(ShoppingApiClient.class);
    private final ShoppingApiIntegrationService service = new ShoppingApiIntegrationService(repository, encryption, client, new ObjectMapper());

    @Test void replacesKeyWithoutReturningOrStoringPlaintext() {
        var entry = new SettingEntry("SHOPPING_API", "ELEVEN_ST", "11번가", null,
                "{\"apiKey\":\"" + encryption.encrypt("old-key") + "\",\"verifiedAt\":\"2026-01-01T00:00:00\"}", 2, false);
        when(repository.findByTypeAndCode("SHOPPING_API", "ELEVEN_ST")).thenReturn(Optional.of(entry));
        var response = service.save(ShoppingApiProvider.ELEVEN_ST,
                new ShoppingApiIntegrationRequest(Map.of("apiKey", "new-key"), false));
        assertThat(entry.getFieldData()).contains("enc:").doesNotContain("new-key", "old-key");
        assertThat(response.values()).isEmpty();
        assertThat(response.configuredFields()).containsExactly("apiKey");
        assertThat(response.verifiedAt()).isNull();
        verify(client, never()).verify(any());
    }
    @Test void retainsBlankSecretAndVerifiesBeforeActivation() {
        var entry = new SettingEntry("SHOPPING_API", "ELEVEN_ST", "11번가", null,
                "{\"apiKey\":\"" + encryption.encrypt("saved-key") + "\"}", 2, false);
        when(repository.findByTypeAndCode("SHOPPING_API", "ELEVEN_ST")).thenReturn(Optional.of(entry));
        var response = service.save(ShoppingApiProvider.ELEVEN_ST,
                new ShoppingApiIntegrationRequest(Map.of("apiKey", ""), true));
        verify(client).verify(argThat(credentials -> credentials.value("apiKey").equals("saved-key")));
        assertThat(response.active()).isTrue();
        assertThat(response.verifiedAt()).isNotNull();
    }
    @Test void ignoresRetiredAndUnsupportedProviderSettings() {
        var old = new SettingEntry("SHOPPING_API", "YES24", "YES24", null, "{}", 1, true);
        var auction = new SettingEntry("SHOPPING_API", "YAHOO_AUCTIONS", "야후 옥션", null, "{}", 2, true);
        when(repository.findByTypeOrderByDisplayOrderAscIdAsc("SHOPPING_API")).thenReturn(List.of(old, auction));
        assertThat(service.activeCredentials()).isEmpty();
        assertThat(service.findAll()).extracting(item -> item.provider()).containsExactly("ELEVEN_ST", "KREAM", "SSG", "BUNJANG", "KAKAO_DEAL", "JOONGNA", "LOTTE_ON", "OLIVE_YOUNG", "KTOWN4U", "LOTTE_HOME_SHOPPING");
    }
    @Test void rejectsActivationUntilTheProviderRequirementsAreComplete() {
        assertThatThrownBy(() -> service.save(ShoppingApiProvider.ELEVEN_ST,
                new ShoppingApiIntegrationRequest(Map.of(), true))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.save(ShoppingApiProvider.SSG,
                new ShoppingApiIntegrationRequest(Map.of(), true))).isInstanceOf(ResponseStatusException.class);
        verify(client, never()).verify(any());
    }
    @Test void failedVerificationDoesNotReplaceWorkingCredentials() {
        var entry = new SettingEntry("SHOPPING_API", "ELEVEN_ST", "11번가", null,
                "{\"apiKey\":\"" + encryption.encrypt("working-key") + "\"}", 2, true);
        var before = entry.getFieldData();
        when(repository.findByTypeAndCode("SHOPPING_API", "ELEVEN_ST")).thenReturn(Optional.of(entry));
        doThrow(new IllegalStateException("upstream secret=private-value")).when(client).verify(any());
        assertThatThrownBy(() -> service.save(ShoppingApiProvider.ELEVEN_ST,
                new ShoppingApiIntegrationRequest(Map.of("apiKey", "new-key"), true)))
                .isInstanceOf(ResponseStatusException.class).hasMessageNotContaining("private-value").hasNoCause();
        assertThat(entry.getFieldData()).isEqualTo(before);
    }
}
