package com.zik00.shop.service.localization;

import com.zik00.shop.controller.auth.LoginProvidersController;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginRegionPolicyTest {
    private final LoginRegionPolicy policy=new LoginRegionPolicy("*","KR","KR","JP,TW,TH");
    private final LoginProvidersController controller=new LoginProvidersController(mock(ClientRegistrationRepository.class),policy);
    @Test void countryFiltersRecommendationsWithoutChangingExistingAllProviderEndpoint(){
        assertThat(controller.providers("JP")).extracting(p->p.id()).containsExactly("google","line","microsoft","amazon","discord","github");
        assertThat(controller.providers("kr")).extracting(p->p.id()).containsExactly("google","kakao","naver","microsoft","discord","github");
        assertThat(controller.providers("US")).extracting(p->p.id()).containsExactly("google","microsoft","amazon","discord","github");
        assertThat(controller.providers("TW")).extracting(p->p.id()).containsExactly("google","line","microsoft","discord","github");
        assertThat(controller.providers(null)).hasSize(8);
        assertThat(controller.providers("JP")).allMatch(p->!p.available());
    }
    @Test void invalidRegionsAreRejectedAndNewRecommendationsAreConfigurable(){
        assertThatThrownBy(()->controller.providers("../../")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThat(new LoginRegionPolicy("*","KR,US","KR","JP").recommends("kakao","US")).isTrue();
        assertThatThrownBy(()->new LoginRegionPolicy("*","NOT_A_COUNTRY","KR","JP")).isInstanceOf(IllegalArgumentException.class);
    }
}
