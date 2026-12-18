package com.zik00.shop.service.integrations;
import org.junit.jupiter.api.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.mock.web.MockHttpServletRequest;
import com.zik00.shop.config.OAuthReauthenticationRequestResolver;
import com.zik00.shop.service.localization.LoginRegionPolicy;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class ExpandedSocialLoginTest {
 @Autowired RuntimeIntegrationSettings settings;@Autowired ClientRegistrationRepository registrations;@Autowired LoginRegionPolicy policy;
 @AfterEach void clear(){settings.invalidate();}
 @Test void newProvidersCanBeConfiguredWithoutRestartAndKeepStateAndTrustedEndpoints(){
  for(String id:List.of("microsoft","amazon","discord","github")){
   for(var entry:Map.of(id+"Enabled","true",id+"ClientId","TEST_"+id,id+"ClientSecret","TEST_SECRET",id+"RedirectUri","http://localhost:5174/login/oauth2/code/"+id).entrySet()){settings.save(entry.getKey(),"SET",entry.getValue(),settings.version(entry.getKey()),true,"TEST");settings.invalidate();}
   var registration=registrations.findByRegistrationId(id);assertThat(registration).isNotNull();assertThat(registration.getProviderDetails().getUserInfoEndpoint().getUri()).startsWith("https://");
   var request=new MockHttpServletRequest("GET","/oauth2/authorization/"+id);request.setServletPath("/oauth2/authorization/"+id);var auth=new OAuthReauthenticationRequestResolver(registrations).resolve(request,id);assertThat(auth.getState()).isNotBlank();assertThat(auth.getRedirectUri()).isEqualTo("http://localhost:5174/login/oauth2/code/"+id);if(!id.equals("amazon"))assertThat(auth.getAdditionalParameters()).containsKey("code_challenge");else assertThat(auth.getAdditionalParameters()).doesNotContainKey("code_challenge");
  }
 }
 @Test void administratorCountryOverridesApplyImmediatelyAndInvalidCodesAreRejected(){
  settings.save("kakaoCountries","SET","JP,US",settings.version("kakaoCountries"),false,"TEST");settings.invalidate();assertThat(policy.recommends("kakao","JP")).isTrue();assertThat(policy.recommends("kakao","KR")).isFalse();assertThatThrownBy(()->RuntimeIntegrationSettings.validate(RuntimeIntegrationSettings.definition("kakaoCountries"),"INVALID",false)).isInstanceOf(IllegalArgumentException.class);
 }
}
