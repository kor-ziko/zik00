package com.zik00.shop.controller.auth;

import java.util.List;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.*;

@RestController
public class LoginProvidersController {
    private final ClientRegistrationRepository registrations;
    private final com.zik00.shop.service.localization.LoginRegionPolicy regions;
    public LoginProvidersController(ClientRegistrationRepository registrations, com.zik00.shop.service.localization.LoginRegionPolicy regions) { this.registrations = registrations; this.regions=regions; }
    public record Provider(String id, boolean available) {}
    @GetMapping("/api/auth/providers")
    public List<Provider> providers(@RequestParam(required=false) String country) {
        String selected=regions.country(country);
        return com.zik00.shop.service.integrations.SocialLoginCatalog.ids().stream()
                .filter(id -> selected==null||regions.recommends(id,selected))
                .map(id -> new Provider(id, registrations.findByRegistrationId(id) != null)).toList();
    }
}
