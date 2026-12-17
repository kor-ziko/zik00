package com.zik00.shop.service.integrations;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter @Setter @Component @ConfigurationProperties("shop.integrations")
public class IntegrationProperties {
 private String openaiKey="",openaiModel="gpt-6.1-terra",braveKey="",browserlessToken="",trackerClientId="",trackerClientSecret="",lineSupportUrl="";
 private int dailyRequestLimit=500;
 private String openaiUrl="https://api.openai.com/v1/responses",braveUrl="https://api.search.brave.com/res/v1/web/search",browserlessUrl="https://production-sfo.browserless.io/content",trackerUrl="https://apis.tracker.delivery/graphql";
 @org.springframework.beans.factory.annotation.Autowired(required=false) private RuntimeIntegrationSettings runtime;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ConnectedServiceSettings connected;
 private String current(String key,String fallback){return runtime==null?fallback:runtime.value(key,fallback);}
 public String getRevision(){return runtime==null?"":runtime.revision();}
 public String getOpenaiKey(){return current("openaiKey",openaiKey);}
 public String getOpenaiModel(){return current("openaiModel",openaiModel);}
 public String getBraveKey(){return current("braveKey",braveKey);}
 public String getBrowserlessToken(){return current("browserlessToken",browserlessToken);}
 public String getTrackerClientId(){return current("trackerClientId",trackerClientId);}
 public String getTrackerClientSecret(){return current("trackerClientSecret",trackerClientSecret);}
 public String getLineSupportUrl(){return current("lineSupportUrl",lineSupportUrl);}
 public int getDailyRequestLimit(){String value=current("dailyRequestLimit",String.valueOf(dailyRequestLimit));return value.isBlank()?0:Integer.parseInt(value);}
 public String getOpenaiUrl(){return current("openaiUrl",openaiUrl);}
 public String getBraveUrl(){return current("braveUrl",braveUrl);}
 public String getBrowserlessUrl(){return current("browserlessUrl",browserlessUrl);}
 public String getTrackerUrl(){return current("trackerUrl",trackerUrl);}
 public String effective(String key){return switch(key){case "openaiKey"->getOpenaiKey();case "openaiModel"->getOpenaiModel();case "braveKey"->getBraveKey();case "browserlessToken"->getBrowserlessToken();case "trackerClientId"->getTrackerClientId();case "trackerClientSecret"->getTrackerClientSecret();case "lineSupportUrl"->getLineSupportUrl();case "dailyRequestLimit"->String.valueOf(getDailyRequestLimit());case "openaiUrl"->getOpenaiUrl();case "braveUrl"->getBraveUrl();case "browserlessUrl"->getBrowserlessUrl();case "trackerUrl"->getTrackerUrl();default->connected==null?"":connected.get(key);};}

 public boolean aiConfigured(){return !getOpenaiKey().isBlank()&&!getOpenaiUrl().isBlank();}
 public boolean searchConfigured(){return !getBraveKey().isBlank()&&!getBraveUrl().isBlank();}
 public boolean renderingConfigured(){return !getBrowserlessToken().isBlank()&&!getBrowserlessUrl().isBlank();}
 public boolean trackingConfigured(){return !getTrackerClientId().isBlank()&&!getTrackerClientSecret().isBlank()&&!getTrackerUrl().isBlank();}
 public String supportUrl(){return getLineSupportUrl().matches("https://(?:lin\\.ee/[A-Za-z0-9]+|line\\.me/R/(?:ti/p|oaMessage)/[A-Za-z0-9@_%+.-]+/?)")?getLineSupportUrl():"";}
}
