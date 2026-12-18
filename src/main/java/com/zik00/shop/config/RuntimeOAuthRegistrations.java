package com.zik00.shop.config;
import com.zik00.shop.service.integrations.RuntimeIntegrationSettings;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.stereotype.Component;

/** Keep Boot's provider scopes/endpoints and PKCE; replace only configured credentials/callbacks. */
@Component
public class RuntimeOAuthRegistrations implements BeanPostProcessor {
 private final ObjectProvider<RuntimeIntegrationSettings> settings;
 public RuntimeOAuthRegistrations(ObjectProvider<RuntimeIntegrationSettings> settings){this.settings=settings;}
 @Override public Object postProcessAfterInitialization(Object bean,String name){return bean instanceof ClientRegistrationRepository repository&&!(bean instanceof Repository)?new Repository(repository,settings):bean;}
 public static class Repository implements ClientRegistrationRepository,Iterable<ClientRegistration> {
  private final ClientRegistrationRepository original;private final ObjectProvider<RuntimeIntegrationSettings> settings;
  public Repository(ClientRegistrationRepository original,ObjectProvider<RuntimeIntegrationSettings> settings){this.original=original;this.settings=settings;}
  @Override public ClientRegistration findByRegistrationId(String id){
   var base=original.findByRegistrationId(id);if(!com.zik00.shop.service.integrations.SocialLoginCatalog.ids().contains(id))return base;if(base==null)base=com.zik00.shop.service.integrations.SocialLoginCatalog.base(id);if(base==null)return null;
   var config=settings.getObject();String defaultEnabled="disabled".equals(base.getClientId())?"false":"true";
   if(!Boolean.parseBoolean(config.value(id+"Enabled",defaultEnabled)))return null;
   String client=config.value(id+"ClientId",base.getClientId()),secret=config.value(id+"ClientSecret",base.getClientSecret()),redirect=config.value(id+"RedirectUri",base.getRedirectUri());if(client.isBlank()||secret.isBlank()||redirect.isBlank()||"disabled".equals(client)||"disabled".equals(secret))return null;
   var builder=ClientRegistration.withClientRegistration(base).clientId(client).clientSecret(secret).redirectUri(redirect);if(id.equals("line"))builder.issuerUri("https://access.line.me");return builder.build();
  }
  @Override public Iterator<ClientRegistration> iterator(){var list=new ArrayList<ClientRegistration>();for(String id:com.zik00.shop.service.integrations.SocialLoginCatalog.ids()){var current=findByRegistrationId(id);if(current!=null)list.add(current);}return list.iterator();}
 }
}
