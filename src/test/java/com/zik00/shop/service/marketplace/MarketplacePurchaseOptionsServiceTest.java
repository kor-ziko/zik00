package com.zik00.shop.service.marketplace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zik00.admin.dto.settings_management.common.SettingEntryResponse;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MarketplacePurchaseOptionsServiceTest {
    @Test
    void activeAdminSettingsOverrideServerDefaultsAndBlankValuesFallBack() {
        var settings = mock(SettingEntryService.class);
        var options = new MarketplacePurchaseOptionsService(settings, 300L, 500L, 250L, null);
        var entry = new SettingEntryResponse(1L, SettingEntryService.MARKETPLACE, "marketplace", "테스트",
                null, Map.of("standardInspectionFee", "0", "photoInspectionFee", "",
                        "agencyFeePercent", "7.5", "estimatedJapanShippingJpy", "850",
                        "kakaoChannelUrl", "https://pf.kakao.com/_test"), 1, true, null, null);
        when(settings.findAll(SettingEntryService.MARKETPLACE)).thenReturn(List.of(entry));

        assertThat(options.options().inspections().get(1).feeJpy()).isZero();
        assertThat(options.options().inspections().get(2).feeJpy()).isEqualTo(500L);
        assertThat(options.options().remittanceFeeJpy()).isEqualTo(250L);
        assertThat(options.support().kakaoChannelUrl()).isEqualTo("https://pf.kakao.com/_test");
        var pricing = options.pricing(new BigDecimal("0.05"), 700, 3500);
        assertThat(pricing.agencyFeeRate()).isEqualByComparingTo("0.075");
        assertThat(pricing.japanShippingJpy()).isEqualTo(850);
        assertThat(pricing.koreaShippingKrw()).isEqualTo(3500);
    }
}
