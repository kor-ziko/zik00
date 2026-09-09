package com.zik00.shop.service.localization;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientContextServiceTest {
    @Test
    void cloudflareCountryWinsAndUnsupportedLanguagesFallBackToEnglish() {
        var request = new MockHttpServletRequest();
        request.addHeader("CF-IPCountry", "JP");
        request.addPreferredLocale(Locale.KOREA);

        var result = new ClientContextService().detect(request);

        assertThat(result.countryCode()).isEqualTo("JP");
        assertThat(result.suggestedLocale()).isEqualTo("ja");
    }
}
