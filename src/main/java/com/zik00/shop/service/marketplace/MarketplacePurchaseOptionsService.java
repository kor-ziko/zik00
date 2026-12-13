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
    public record Options(List<Inspection> inspections, Long remittanceFeeJpy, Long manualPurchaseFeeJpy) { }
    public record Support(String kakaoChannelUrl) { }
    public record Pricing(BigDecimal agencyFeeRate, long japanShippingJpy, long koreaShippingKrw) { }

    private final SettingEntryService settings;
    private final Long standard;
    private final Long photo;
    private final Long remittance;
    private final Long manual;

    public MarketplacePurchaseOptionsService(
            SettingEntryService settings,
            @Value("${shop.marketplace.inspection.standard-fee-jpy:#{null}}") Long standard,
            @Value("${shop.marketplace.inspection.photo-fee-jpy:#{null}}") Long photo,
            @Value("${shop.marketplace.remittance-fee-jpy:#{null}}") Long remittance,
            @Value("${shop.marketplace.manual-purchase-fee-jpy:#{null}}") Long manual) {
        this.settings = settings;
        for (Long fee : new Long[]{standard, photo, remittance, manual}) {
            if (fee != null && fee < 0) throw new IllegalArgumentException("수수료는 음수일 수 없습니다.");
        }
        this.standard = standard;
        this.photo = photo;
        this.remittance = remittance;
        this.manual = manual;
    }

    public Options options() {
        Map<String, String> fields = activeFields();
        return new Options(List.of(
                new Inspection("none", "미검수", "입고 시 무게만 확인", 0L),
                new Inspection("standard", "일반 검수", "외관·수량·선택 옵션 확인",
                        fee(fields, "standardInspectionFee", standard)),
                new Inspection("photo", "사진 검수", "일반 검수 및 상품 외관 사진 촬영",
                        fee(fields, "photoInspectionFee", photo))),
                fee(fields, "remittanceFee", remittance), fee(fields, "manualPurchaseFee", manual));
    }

    public Support support() {
        return new Support(activeFields().getOrDefault("kakaoChannelUrl", "").trim());
    }

    public Pricing pricing(BigDecimal defaultRate, long defaultJapan, long defaultKorea) {
        Map<String, String> fields = activeFields();
        String value = fields.getOrDefault("agencyFeePercent", "").trim();
        BigDecimal rate = value.matches("[0-9]{1,3}(?:[.][0-9]{1,4})?")
                ? new BigDecimal(value).movePointLeft(2) : defaultRate;
        if (rate.compareTo(BigDecimal.ONE) > 0) rate = defaultRate;
        return new Pricing(rate, fee(fields, "estimatedJapanShippingJpy", defaultJapan),
                fee(fields, "koreaShippingKrw", defaultKorea));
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
