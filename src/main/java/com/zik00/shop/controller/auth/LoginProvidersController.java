package com.zik00.shop.controller.auth;

import java.util.List;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.*;

@RestController
public class LoginProvidersController {
    private final ClientRegistrationRepository registrations;
    public LoginProvidersController(ClientRegistrationRepository registrations) { this.registrations = registrations; }
    public record Provider(String id, boolean available) {}
    @GetMapping("/api/auth/providers")
    public List<Provider> providers() {
        return List.of("google", "kakao", "naver", "line").stream()
                .map(id -> new Provider(id, registrations.findByRegistrationId(id) != null)).toList();
    }
}
