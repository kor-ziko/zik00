package com.zik00.admin.service.settings_management.operations;

import com.zik00.shop.service.payment.EximbayProperties;
import java.util.List;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;

@Service
public class OperationsStatusService {
    public record LoginProvider(String id, boolean configured) { }
    public record Status(List<LoginProvider> loginProviders, boolean paymentConfigured, boolean paymentTestMode) { }

    private final ClientRegistrationRepository registrations;
    private final EximbayProperties payment;

    public OperationsStatusService(ClientRegistrationRepository registrations, EximbayProperties payment) {
        this.registrations = registrations;
        this.payment = payment;
    }

    public Status status() {
        var providers = List.of("google", "kakao", "naver").stream().map(id -> {
            var registration = registrations.findByRegistrationId(id);
            return new LoginProvider(id, registration != null && !registration.getClientId().isBlank());
        }).toList();
        return new Status(providers, payment.configured(), payment.isTest());
    }
}
