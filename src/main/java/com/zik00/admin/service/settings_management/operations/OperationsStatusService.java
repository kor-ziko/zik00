package com.zik00.admin.service.settings_management.operations;

import com.zik00.shop.service.payment.EximbayProperties;
import java.util.List;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;

@Service
public class OperationsStatusService {
    public record LoginProvider(String id, boolean configured, String callbackUrl, String expectedCallbackUrl, boolean callbackMatches) { }
    public record Status(List<LoginProvider> loginProviders, boolean paymentConfigured, boolean paymentTestMode,java.util.Map<String,Boolean> integrations) { }
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.IntegrationProperties integrations;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.ConnectedServiceSettings connected;

    private final ClientRegistrationRepository registrations;
    private final EximbayProperties payment;
    private final com.zik00.shop.config.WebClientOrigins origins;

    public OperationsStatusService(ClientRegistrationRepository registrations, EximbayProperties payment, com.zik00.shop.config.WebClientOrigins origins) {
        this.registrations = registrations;
        this.payment = payment;
        this.origins = origins;
    }

    public Status status() {
        var providers = com.zik00.shop.service.integrations.SocialLoginCatalog.ids().stream().map(id -> {
            var registration = registrations.findByRegistrationId(id);
            String expected = origins.clientBaseUrl() + "/login/oauth2/code/" + id;
            String callback = registration == null ? "" : registration.getRedirectUri();
            return new LoginProvider(id, registration != null && !registration.getClientId().isBlank(), callback, expected, expected.equals(callback));
        }).toList();
        return new Status(providers, payment.configured(), payment.isTest(),integrations==null?java.util.Map.of():java.util.Map.of("OpenAI 이미지·자연어 분석",integrations.aiConfigured(),"Brave 쇼핑몰 검색",integrations.searchConfigured(),"Browserless 페이지 렌더링",integrations.renderingConfigured(),"Delivery Tracker 배송 조회",integrations.trackingConfigured(),"LINE 상담",!integrations.supportUrl().isBlank(),"AfterShip 배송 조회",connected!=null&&!connected.get("aftershipKey").isBlank(),"Easyship 세금·관세",connected!=null&&!connected.get("easyshipKey").isBlank()));
    }
}
