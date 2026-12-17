package com.zik00.shop.service.integrations;
import com.zik00.admin.controller.settings_management.operations.IntegrationSettingsController;
import com.zik00.shop.service.payment.EximbayProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.junit.jupiter.api.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class ConnectedServicesRuntimeTest {
 @Autowired RuntimeIntegrationSettings settings;@Autowired ClientRegistrationRepository registrations;@Autowired IntegrationSettingsController controller;@Autowired EximbayProperties payment;@Autowired JwtDecoderFactory<ClientRegistration> decoders;
 @BeforeEach @AfterEach void clear(){settings.invalidate();}
 void set(String key,String value){settings.save(key,"SET",value,settings.version(key),false,"TEST");settings.invalidate();}
 @Test void googleCredentialsChangeWithoutLosingScopesOrProviderEndpoints(){
  var before=registrations.findByRegistrationId("google");assertThat(before!=null).isTrue();set("googleClientId","TEST_GOOGLE_ID");set("googleClientSecret","TEST_GOOGLE_SECRET");var after=registrations.findByRegistrationId("google");assertThat(after.getClientId().equals("TEST_GOOGLE_ID")).isTrue();assertThat(after.getClientSecret().equals("TEST_GOOGLE_SECRET")).isTrue();assertThat(after.getScopes()).isEqualTo(before.getScopes());assertThat(after.getProviderDetails().getAuthorizationUri()).isEqualTo(before.getProviderDetails().getAuthorizationUri());
 }
 @Test void disabledProviderIsUnavailableAndCanBeRestored(){set("kakaoEnabled","false");assertThat(registrations.findByRegistrationId("kakao")).isNull();set("kakaoEnabled","true");assertThat(registrations.findByRegistrationId("kakao")!=null).isTrue();}
 @Test void lineLoginCanBeConfiguredAndDisabledWithoutAffectingSupport(){set("lineEnabled","false");assertThat(registrations.findByRegistrationId("line")).isNull();set("lineClientId","TEST_LINE_ID");set("lineClientSecret","0123456789abcdef0123456789abcdef");set("lineEnabled","true");assertThat(registrations.findByRegistrationId("line").getScopes()).contains("openid","email");assertThat(controller.list()).extracting(IntegrationSettingsController.Field::group).contains("LINE 로그인","LINE");set("lineEnabled","false");assertThat(registrations.findByRegistrationId("line")).isNull();}
 @Test void callbackOverrideIsActuallyUsed(){String callback="http://127.0.0.1:5174/login/oauth2/code/google";settings.save("googleRedirectUri","SET",callback,settings.version("googleRedirectUri"),true,"TEST");settings.invalidate();assertThat(registrations.findByRegistrationId("google").getRedirectUri()).isEqualTo(callback);}
 @Test void googleSecretRotationInvalidatesTheCachedDecoder(){set("googleClientId","TEST_GOOGLE_CHANNEL");set("googleClientSecret","TEST_GOOGLE_SECRET_OLD_32_CHARACTERS");var first=decoders.createDecoder(registrations.findByRegistrationId("google"));set("googleClientSecret","TEST_GOOGLE_SECRET_NEW_32_CHARACTERS");var second=decoders.createDecoder(registrations.findByRegistrationId("google"));assertThat(first).isNotSameAs(second);}
 @Test void paymentSettingsFollowAdminOverridesAndRequireMatchingModeAndKey(){set("eximbayEnabled","true");set("eximbayMode","live");set("eximbayMid","TEST_MERCHANT");set("eximbayApiKey","live_TEST_ONLY");settings.save("eximbayCallbackUrl","SET","https://api.eximbay.com",settings.version("eximbayCallbackUrl"),true,"TEST");settings.invalidate();assertThat(payment.mid().equals("TEST_MERCHANT")).isTrue();assertThat(payment.apiKey().equals("live_TEST_ONLY")).isTrue();assertThat(payment.isTest()).isFalse();assertThat(payment.configured()).isTrue();set("eximbayMode","test");assertThat(payment.configured()).isFalse();}
 @Test void allExistingServiceCredentialsRemainMaskedInMetadata(){set("googleClientSecret","TEST_GOOGLE_PRIVATE");set("eximbayApiKey","live_TEST_PRIVATE");var fields=controller.list();assertThat(fields).extracting(IntegrationSettingsController.Field::group).contains("Google 로그인","카카오 로그인","네이버 로그인","Eximbay 결제","환율·세관 자료","카카오 상담");assertThat(fields.stream().filter(IntegrationSettingsController.Field::secret).allMatch(f->f.value().isEmpty())).isTrue();}
 @Test void pgCredentialsCannotBeSentToAnArbitraryDomain(){assertThatThrownBy(()->RuntimeIntegrationSettings.validate(RuntimeIntegrationSettings.definition("eximbayLiveUrl"),"https://example.test",true)).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->RuntimeIntegrationSettings.validate(RuntimeIntegrationSettings.definition("eximbayMode"),"production",false)).isInstanceOf(IllegalArgumentException.class);}
}
