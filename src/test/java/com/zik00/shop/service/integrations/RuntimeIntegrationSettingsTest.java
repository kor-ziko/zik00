package com.zik00.shop.service.integrations;
import com.zik00.admin.controller.settings_management.operations.IntegrationSettingsController;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class RuntimeIntegrationSettingsTest {
 @Autowired RuntimeIntegrationSettings settings;@Autowired IntegrationProperties properties;@Autowired IntegrationSettingsController controller;@Autowired JdbcTemplate jdbc;
 @BeforeEach @AfterEach void invalidate(){settings.invalidate();}
 @Autowired org.springframework.security.oauth2.client.registration.ClientRegistrationRepository registrations;
 @Test void naverCanBeEnabledFromAdminWithoutRestartOrEnvironmentKeys(){
  for(var entry:java.util.Map.of("naverEnabled","true","naverClientId","TEST-NAVER-ID","naverClientSecret","TEST-NAVER-SECRET","naverRedirectUri","https://client.zikmarket.com/login/oauth2/code/naver").entrySet()){
   settings.save(entry.getKey(),"SET",entry.getValue(),settings.version(entry.getKey()),true,"TEST");settings.invalidate();
  }
  var registration=registrations.findByRegistrationId("naver");
  assertThat(registration).isNotNull();assertThat(registration.getClientId()).isEqualTo("TEST-NAVER-ID");
  assertThat(registration.getRedirectUri()).isEqualTo("https://client.zikmarket.com/login/oauth2/code/naver");
  assertThat(controller.list().stream().filter(field->field.key().equals("naverClientSecret")).findFirst().orElseThrow().value()).isEmpty();
  settings.save("naverEnabled","SET","false",settings.version("naverEnabled"),false,"TEST");settings.invalidate();
  assertThat(registrations.findByRegistrationId("naver")).isNull();
 }
 @Test void keysAreEncryptedAndNeverReturnedToAdmin(){long version=settings.version("openaiKey");settings.save("openaiKey","SET","TEST_ONLY_SECRET_ABC",version,false,"TEST");settings.invalidate();assertThat(properties.getOpenaiKey()).isEqualTo("TEST_ONLY_SECRET_ABC");String stored=jdbc.queryForObject("select ciphertext from integration_runtime_settings where setting_key='openaiKey'",String.class);assertThat(stored).startsWith("enc:").doesNotContain("TEST_ONLY_SECRET_ABC");var metadata=controller.list().stream().filter(f->f.key().equals("openaiKey")).findFirst().orElseThrow();assertThat(metadata.value()).isEmpty();assertThat(metadata.configured()).isTrue();assertThat(metadata.overridden()).isTrue();}
 @Test void disablingDoesNotFallBackToEnvironmentAndResetRestoresEnvironmentMode(){long v=settings.version("braveKey");settings.save("braveKey","SET","TEST_ONLY_BRAVE",v,false,"TEST");settings.invalidate();settings.save("braveKey","DISABLE","",settings.version("braveKey"),false,"TEST");settings.invalidate();assertThat(properties.getBraveKey()).isEmpty();assertThat(settings.overridden("braveKey")).isTrue();settings.save("braveKey","RESET","",settings.version("braveKey"),false,"TEST");settings.invalidate();assertThat(settings.overridden("braveKey")).isFalse();}
 @Test void staleVersionCannotOverwriteANewerKey(){long v=settings.version("trackerClientSecret");settings.save("trackerClientSecret","SET","FIRST_TEST_VALUE",v,false,"TEST");settings.invalidate();assertThatThrownBy(()->settings.save("trackerClientSecret","SET","STALE_TEST_VALUE",v,false,"TEST")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);assertThat(properties.getTrackerClientSecret()).isEqualTo("FIRST_TEST_VALUE");}
 @Test void blankKeysUnknownSettingsAndInvalidLimitsAreRejected(){assertThatThrownBy(()->settings.save("openaiKey","SET","",0,false,"TEST")).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->settings.save("jwtPrivateKey","SET","CHANGED",0,false,"TEST")).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->settings.save("dailyRequestLimit","SET","-1",0,false,"TEST")).isInstanceOf(IllegalArgumentException.class);}
 @Test void localUrlsAndUnconfirmedEndpointsAreRejected(){assertThatThrownBy(()->RuntimeIntegrationSettings.validate(RuntimeIntegrationSettings.definition("openaiUrl"),"https://127.0.0.1/v1/responses",true)).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->RuntimeIntegrationSettings.validate(RuntimeIntegrationSettings.definition("openaiUrl"),"https://api.openai.com/v1/responses",false)).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->RuntimeIntegrationSettings.validate(RuntimeIntegrationSettings.definition("openaiUrl"),"https://api.openai.com/v1/responses?api_key=SECRET",true)).isInstanceOf(IllegalArgumentException.class);}
 @Test void quotaAndCacheRevisionChangeWithoutRestart(){long version=settings.version("dailyRequestLimit");String before=properties.getRevision();settings.save("dailyRequestLimit","SET","42",version,false,"TEST");settings.invalidate();assertThat(properties.getDailyRequestLimit()).isEqualTo(42);assertThat(properties.getRevision()).isNotEqualTo(before);}
}
