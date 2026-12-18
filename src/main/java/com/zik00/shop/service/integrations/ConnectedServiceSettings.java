package com.zik00.shop.service.integrations;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import java.util.*;

/** Environment values remain the fallback; administrator overrides never rewrite .env. */
@Service
public class ConnectedServiceSettings {
 @org.springframework.beans.factory.annotation.Autowired private org.springframework.beans.factory.ObjectProvider<com.zik00.admin.service.settings_management.common.SettingEntryService> settings;
 private final RuntimeIntegrationSettings runtime;private final Environment env;
 public ConnectedServiceSettings(RuntimeIntegrationSettings runtime,Environment env){this.runtime=runtime;this.env=env;}
 public String value(String key,String fallback){return runtime.value(key,fallback);}
 public String revision(){return runtime.revision();}
 public String get(String key){return runtime.value(key,fallback(key));}
 public String fallback(String key){
  for(String provider:SocialLoginCatalog.ids()){
   String client=env.getProperty("spring.security.oauth2.client.registration."+provider+".client-id","");
   if(key.equals(provider+"Enabled"))return (client.isBlank()||client.equals("disabled"))?"false":"true";
   if(key.equals(provider+"Countries"))return env.getProperty("shop.auth.login.regions."+provider,SocialLoginCatalog.defaultCountries(provider));
   if(key.equals(provider+"ClientId"))return client.equals("disabled")?"":client;
   if(key.equals(provider+"ClientSecret")){String secret=env.getProperty("spring.security.oauth2.client.registration."+provider+".client-secret","");return secret.equals("disabled")?"":secret;}
   if(key.equals(provider+"RedirectUri"))return env.getProperty("spring.security.oauth2.client.registration."+provider+".redirect-uri",env.getProperty("shop.frontend.base-url","http://localhost:5174")+"/login/oauth2/code/"+provider);
  }
  for(var mall:ShoppingSearchProvider.ALL)if(key.startsWith(mall.prefix()))return mall.fallback(key.substring(mall.prefix().length()));
  return switch(key){
   case "aftershipKey"->env.getProperty("AFTERSHIP_API_KEY","");case "aftershipUrl"->env.getProperty("AFTERSHIP_TRACKING_URL","https://api.aftership.com/tracking/2026-07/trackings");
   case "easyshipKey"->env.getProperty("EASYSHIP_API_TOKEN","");case "easyshipUrl"->env.getProperty("EASYSHIP_TAX_URL","https://public-api.easyship.com/2024-09/taxes_and_duties");
   case "eximbayEnabled"->env.getProperty("shop.payment.eximbay.enabled","false");case "eximbayMode"->env.getProperty("shop.payment.eximbay.mode","test");
   case "eximbayMid"->env.getProperty("shop.payment.eximbay.mid","");case "eximbayApiKey"->env.getProperty("shop.payment.eximbay.api-key","");
   case "eximbayCallbackUrl"->env.getProperty("shop.payment.eximbay.callback-base-url","");case "eximbayClientUrl"->env.getProperty("shop.payment.eximbay.client-base-url","http://localhost:5174");
   case "eximbayTestUrl"->"https://api-test.eximbay.com";case "eximbayLiveUrl"->"https://api.eximbay.com";
   case "ecbUrl"->env.getProperty("shop.exchange.ecb-url","https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml");
   case "customsExchangeUrl"->env.getProperty("shop.customs.japan.exchange-index-url","https://www.customs.go.jp/english/kawase/index_e.htm");
   case "customsTariffUrl"->env.getProperty("shop.customs.japan.simplified-tariff-url","https://www.customs.go.jp/english/c-answer_e/imtsukan/1001_e.htm");
   case "customsTaxUrl"->env.getProperty("shop.customs.japan.consumption-tax-url","https://www.customs.go.jp/english/c-answer_e/imtsukan/1111_e.htm");
   case "kakaoSupportUrl"->settings.getObject().findAll("MARKETPLACE").stream().filter(com.zik00.admin.dto.settings_management.common.SettingEntryResponse::active).map(e->e.fields().getOrDefault("kakaoChannelUrl","")).findFirst().orElse("");
   default->throw new IllegalArgumentException("지원하지 않는 기존 서비스 설정입니다.");
  };
 }
}
