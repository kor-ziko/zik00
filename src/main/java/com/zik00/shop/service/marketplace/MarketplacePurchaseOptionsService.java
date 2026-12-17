package com.zik00.shop.service.marketplace;

import com.zik00.admin.dto.settings_management.common.SettingEntryResponse;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MarketplacePurchaseOptionsService {
    public record Inspection(String code, String name, String description, Long feeJpy) { }
    public record Options(List<Inspection> inspections) { }
    public record Support(String kakaoChannelUrl) { }
    public record Pricing(BigDecimal agencyFeeRate, long koreaShippingKrw) { }

    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.ConnectedServiceSettings connected;
    private final SettingEntryService settings;
    private final Long standard;
    private final Long photo;

    public MarketplacePurchaseOptionsService(
            SettingEntryService settings,
            @Value("${shop.marketplace.inspection.standard-fee-jpy:#{null}}") Long standard,
            @Value("${shop.marketplace.inspection.photo-fee-jpy:#{null}}") Long photo) {
        this.settings = settings;
        for (Long fee : new Long[]{standard, photo}) {
            if (fee != null && fee < 0) throw new IllegalArgumentException("수수료는 음수일 수 없습니다.");
        }
        this.standard = standard;
        this.photo = photo;
    }

    public Options options() {
        Map<String, String> fields = activeFields();
        return new Options(List.of(
                new Inspection("none", "미검수", "입고 시 무게만 확인", 0L),
                new Inspection("standard", "일반 검수", "외관·수량·선택 옵션 확인",
                        fee(fields, "standardInspectionFee", standard)),
                new Inspection("photo", "사진 검수", "일반 검수 및 상품 외관 사진 촬영",
                        fee(fields, "photoInspectionFee", photo))));
    }

    public Support support() {
        String fallback=activeFields().getOrDefault("kakaoChannelUrl", "").trim();return new Support(connected==null?fallback:connected.value("kakaoSupportUrl",fallback));
    }

    public Pricing pricing(BigDecimal defaultRate, long defaultKorea) {
        Map<String, String> fields = activeFields();
        String value = fields.getOrDefault("agencyFeePercent", "").trim();
        BigDecimal rate = value.matches("[0-9]{1,3}(?:[.][0-9]{1,4})?")
                ? new BigDecimal(value).movePointLeft(2) : defaultRate;
        if (rate.compareTo(BigDecimal.ONE) > 0) rate = defaultRate;
        return new Pricing(rate, fee(fields, "koreaShippingKrw", defaultKorea));
    }

    private Map<String, String> activeFields() {
        return settings.findAll(SettingEntryService.MARKETPLACE).stream()
                .filter(SettingEntryResponse::active).map(SettingEntryResponse::fields)
                .findFirst().orElseGet(Map::of);
    }

    private Long fee(Map<String, String> fields, String key, Long fallback) {
        String value = fields.getOrDefault(key, "").trim();
        return value.matches("[0-9]{1,8}") ? Long.valueOf(value) : fallback;
    }
}
