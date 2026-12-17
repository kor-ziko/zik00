package com.zik00.shop.service.payment;

import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import com.zik00.shop.dto.payment.PaymentMethodResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CountryPaymentMethodsTest {
    private final SettingEntryRepository settings = mock(SettingEntryRepository.class);
    private final EximbayGateway gateway = mock(EximbayGateway.class);
    private final CountryPaymentMethods service = new CountryPaymentMethods(settings, gateway, new ObjectMapper());
    private final PaymentMethodResponse card = new PaymentMethodResponse("P000", "Card", "");
    private final PaymentMethodResponse paypal = new PaymentMethodResponse("P001", "PayPal", "");

    @Test
    void countrySettingRestrictsThePaymentCatalog() {
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD"))
                .thenReturn(List.of(setting("KR", true, " P001,unknown ")));
        when(gateway.supportedPaymentMethods()).thenReturn(List.of(card, paypal));
        assertThat(service.forCountry("KR")).containsExactly(paypal);
    }

    @Test
    void inactiveAndOtherCountrySettingsKeepTheMerchantDefaults() {
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD"))
                .thenReturn(List.of(setting("KR", false, "P001"), setting("US", true, "P001")));
        when(gateway.paymentMethods()).thenReturn(List.of(card));
        assertThat(service.forCountry("KR")).containsExactly(card);
    }

    @Test
    void existingCheckoutRequestsUseJapanWhenCountryWasNotProvided() {
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD"))
                .thenReturn(List.of(setting("JP", true, "P001")));
        when(gateway.supportedPaymentMethods()).thenReturn(List.of(card, paypal));
        assertThat(service.forCountry(null)).containsExactly(paypal);
        assertThat(EximbayGateway.paymentLanguage(null)).isEqualTo("JP");
    }

    @Test
    void merchantDefaultsCannotLeakKoreanWalletsIntoJapaneseCheckout() {
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD")).thenReturn(List.of());
        var kakao = new PaymentMethodResponse("P302", "Kakao", "");
        var paypay = new PaymentMethodResponse("P354", "PayPay", "");
        when(gateway.paymentMethods()).thenReturn(List.of(card, kakao, paypay));
        assertThat(service.forCountry("jp")).containsExactly(card, paypay);
        assertThat(service.forCountry("KR")).containsExactly(card, kakao);
    }

    @Test
    void explicitEmptyCountrySelectionDisablesPaymentsWithoutFallingBack() {
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD")).thenReturn(List.of(setting("JP", true, "")));
        when(gateway.supportedPaymentMethods()).thenReturn(List.of(card, paypal));
        assertThat(service.forCountry("JP")).isEmpty();
        verify(gateway, never()).paymentMethods();
    }

    @Test
    void oldCrossCountrySelectionsAreFilteredAtCheckout() {
        when(settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD")).thenReturn(List.of(setting("JP", true, "P000,P302,P354")));
        var kakao = new PaymentMethodResponse("P302", "Kakao", "");
        var paypay = new PaymentMethodResponse("P354", "PayPay", "");
        when(gateway.supportedPaymentMethods()).thenReturn(List.of(card, kakao, paypay));
        assertThat(service.forCountry("JP")).containsExactly(card, paypay);
    }

    private SettingEntry setting(String country, boolean active, String methods) {
        return new SettingEntry("COUNTRY_PAYMENT_METHOD", country, country, null,
                "{\"paymentMethods\":\"" + methods + "\"}", 0, active);
    }
}
