package com.zik00.shop.service.localization;

import com.zik00.shop.dto.localization.ClientContextResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ClientContextService {
    private static final Set<String> KNOWN_COUNTRIES = Set.of(
            "JP", "KR", "US", "GB", "CA", "AU", "NZ", "SG", "DE", "FR", "IT", "ES",
            "CN", "HK", "TH", "PH", "MY", "CH", "TW", "ID"
    );

    public ClientContextResponse detect(HttpServletRequest request) {
        String country = normalizeCountry(request.getHeader("CF-IPCountry"));
        if (country == null) country = countryFromLanguage(request.getLocale());
        return new ClientContextResponse(country, suggestedLocale(country));
    }

    private String normalizeCountry(String value) {
        if (value == null) return null;
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return KNOWN_COUNTRIES.contains(normalized) ? normalized : null;
    }

    private String countryFromLanguage(Locale locale) {
        String country = normalizeCountry(locale == null ? null : locale.getCountry());
        if (country != null) return country;
        return locale != null && "ko".equals(locale.getLanguage()) ? "KR"
                : locale != null && "ja".equals(locale.getLanguage()) ? "JP" : "US";
    }

    private String suggestedLocale(String country) {
        return "KR".equals(country) ? "ko" : "JP".equals(country) ? "ja" : "en";
    }
}
