package com.zik00.shop.service.payment;

import com.zik00.admin.controller.settings_management.country_payment_method.CountryPaymentMethodController;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import com.zik00.admin.dto.settings_management.common.SettingEntryRequest;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import java.util.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class EximbayPaymentCatalogTest {
    @Test void publicPaymentCodesAreCompleteUniqueAndCountryAssociated() {
        // Eximbay public Payment method code table, reviewed 2026-12-17 (bank/acquirer codes excluded).
        var official = Set.of(("P000 P110 P111 P112 P113 P114 P115 P116 P117 P119 P120 P121 P122 P123 P124 P125 P126 P127 P128 P129 P130 P301 P302 P303 P304 P305 P015 P307 P308 "
                + "P101 P102 P103 P104 P106 P107 P108 P109 P001 P002 P003 P006 P141 P142 P143 P144 P174 P175 P176 P177 P178 P179 P195 P197 P198 P091 P092 P093 P094 P095 P199 P096 P097 P098 P300 P310 P350 P351 P352 P353 P354").split(" "));
        var catalog = new CountryPaymentMethodController(mock(SettingEntryService.class)).catalog();
        assertThat(catalog.paymentMethods()).extracting(item -> item.code()).containsExactlyInAnyOrderElementsOf(official);
        assertThat(catalog.countries()).extracting(item -> item.code()).contains("JP", "KR", "ID", "TW");
        assertThat(EximbayPaymentMethod.PAYPAY.countries()).containsExactly("JP");
        assertThat(EximbayPaymentMethod.NAVER_PAY.availableForCountry("JP")).isFalse();
        assertThat(EximbayPaymentMethod.PAYPAY.availableForCountry("KR")).isFalse();
        assertThat(EximbayPaymentMethod.CARD.availableForCountry("JP")).isTrue();
        assertThat(EximbayPaymentMethod.BC.countries()).containsExactly("KR");
        assertThat(EximbayPaymentMethod.SHOPEEPAY_TH.countries()).containsExactly("TH");
    }

    @Test void savingRequiresCountryEligibilityAndExplicitContractConfirmation() {
        var repository = mock(SettingEntryRepository.class);
        var service = new SettingEntryService(repository, new ObjectMapper());
        assertThatThrownBy(() -> service.create("COUNTRY_PAYMENT_METHOD", request("P302", true), false))
                .hasMessageContaining("지원하지 않는 Eximbay");
        assertThatThrownBy(() -> service.create("COUNTRY_PAYMENT_METHOD", request("P354", false), false))
                .hasMessageContaining("사용 승인을 확인");
        verify(repository, never()).save(any());
    }

    @Test void approvedSelectionsAndEmptySelectionsCanBeSaved() {
        var repository = mock(SettingEntryRepository.class);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        var service = new SettingEntryService(repository, new ObjectMapper());
        assertThat(service.create("COUNTRY_PAYMENT_METHOD", request("P354,P000", true), false).fields().get("paymentMethods")).isEqualTo("P354,P000");
        assertThat(service.create("COUNTRY_PAYMENT_METHOD", request("", false), false).fields().get("paymentMethods")).isEmpty();
    }

    private SettingEntryRequest request(String methods, boolean confirmed) {
        return new SettingEntryRequest("JP", "일본", null, Map.of("paymentMethods", methods, "contractConfirmed", String.valueOf(confirmed)), 0, true);
    }
}
