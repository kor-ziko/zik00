package com.zik00.shop.service.payment;

import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import com.zik00.shop.dto.payment.PaymentMethodResponse;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class CountryPaymentMethods {
    private final SettingEntryRepository settings;
    private final EximbayGateway gateway;
    private final ObjectMapper mapper;

    public CountryPaymentMethods(SettingEntryRepository settings, EximbayGateway gateway, ObjectMapper mapper) {
        this.settings = settings;
        this.gateway = gateway;
        this.mapper = mapper;
    }

    public List<PaymentMethodResponse> forCountry(String countryCode) {
        String country = countryCode == null || countryCode.isBlank() ? "JP" : countryCode;
        var setting = settings.findByTypeOrderByDisplayOrderAscIdAsc("COUNTRY_PAYMENT_METHOD").stream()
                .filter(SettingEntry::isActive)
                .filter(entry -> entry.getCode().equalsIgnoreCase(country))
                .findFirst();
        if (setting.isEmpty()) return gateway.paymentMethods();
        try {
            Map<?, ?> fields = mapper.readValue(setting.get().getFieldData(), Map.class);
            Object configured = fields.get("paymentMethods");
            Set<String> allowed = Arrays.stream((configured == null ? "" : configured.toString()).split(","))
                    .map(String::strip).collect(Collectors.toSet());
            return gateway.supportedPaymentMethods().stream()
                    .filter(method -> allowed.contains(method.code())).toList();
        } catch (RuntimeException exception) {
            throw new IllegalStateException("국가별 결제수단 설정을 확인해 주세요.", exception);
        }
    }
}
