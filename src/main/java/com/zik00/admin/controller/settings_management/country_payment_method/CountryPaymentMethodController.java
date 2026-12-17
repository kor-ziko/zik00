package com.zik00.admin.controller.settings_management.country_payment_method;

import com.zik00.admin.controller.settings_management.common.SettingEntryControllerSupport;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import com.zik00.shop.service.payment.EximbayPaymentMethod;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings-management/country-payment-methods")
public class CountryPaymentMethodController extends SettingEntryControllerSupport {
    public CountryPaymentMethodController(SettingEntryService service) {
        super(service, "COUNTRY_PAYMENT_METHOD", false);
    }

    @GetMapping("/catalog")
    public CatalogResponse catalog() {
        Locale korean = Locale.KOREAN;
        List<CountryResponse> countries = Arrays.stream(Locale.getISOCountries())
                .map(code -> new CountryResponse(code, new Locale.Builder().setRegion(code).build().getDisplayCountry(korean)))
                .sorted(Comparator.comparing(CountryResponse::name))
                .toList();
        List<PaymentMethodResponse> methods = Arrays.stream(EximbayPaymentMethod.values())
                .map(method -> new PaymentMethodResponse(method.code(), method.label(), method.description(), method.countries(), method.category()))
                .toList();
        return new CatalogResponse(countries, methods);
    }

    public record CatalogResponse(List<CountryResponse> countries, List<PaymentMethodResponse> paymentMethods) {}
    public record CountryResponse(String code, String name) {}
    public record PaymentMethodResponse(String code, String label, String description, java.util.Set<String> countries, String category) {}
}
