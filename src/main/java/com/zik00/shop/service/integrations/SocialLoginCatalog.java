package com.zik00.shop.service.integrations;
import java.util.*;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.*;
public record SocialLoginCatalog(String id,String name,String countries) {
 public static final List<SocialLoginCatalog> ALL=List.of(new SocialLoginCatalog("google","Google 로그인","*"),new SocialLoginCatalog("kakao","카카오 로그인","KR"),new SocialLoginCatalog("naver","네이버 로그인","KR"),new SocialLoginCatalog("line","LINE 로그인","JP,TW,TH"),new SocialLoginCatalog("microsoft","Microsoft 로그인","*"),new SocialLoginCatalog("amazon","Amazon 로그인","JP,US,GB,DE,FR,IT,ES,CA,AU"),new SocialLoginCatalog("discord","Discord 로그인","*"),new SocialLoginCatalog("github","GitHub 로그인","*"));
 public static List<String> ids(){return ALL.stream().map(SocialLoginCatalog::id).toList();}
 public static String label(String id){return ALL.stream().filter(p->p.id.equals(id)).findFirst().orElseThrow().name;}
 public static String defaultCountries(String id){return ALL.stream().filter(p->p.id.equals(id)).findFirst().orElseThrow().countries;}
 public static Set<String> parseCountries(String raw){var result=new HashSet<String>();if(raw.isBlank())return Set.of();for(String item:raw.split(",",-1)){String code=item.strip().toUpperCase(Locale.ROOT);if(!code.equals("*")&&!Set.of(Locale.getISOCountries()).contains(code))throw new IllegalArgumentException("국가 코드는 쉼표로 구분한 ISO 2자리 또는 *로 입력하세요.");result.add(code);}return Set.copyOf(result);}
 public static ClientRegistration base(String id){
  var builder=ClientRegistration.withRegistrationId(id).clientId("disabled").clientSecret("disabled").clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST).authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).redirectUri("{baseUrl}/login/oauth2/code/{registrationId}").clientName(label(id)).userNameAttributeName("id");
  return switch(id){
   case "microsoft"->builder.authorizationUri("https://login.microsoftonline.com/common/oauth2/v2.0/authorize").tokenUri("https://login.microsoftonline.com/common/oauth2/v2.0/token").userInfoUri("https://graph.microsoft.com/v1.0/me").scope("https://graph.microsoft.com/User.Read").build();
   case "amazon"->builder.authorizationUri("https://www.amazon.com/ap/oa").tokenUri("https://api.amazon.com/auth/o2/token").userInfoUri("https://api.amazon.com/user/profile").userNameAttributeName("user_id").scope("profile").build();
   case "discord"->builder.authorizationUri("https://discord.com/oauth2/authorize").tokenUri("https://discord.com/api/oauth2/token").userInfoUri("https://discord.com/api/users/@me").scope("identify","email").build();
   case "github"->builder.authorizationUri("https://github.com/login/oauth/authorize").tokenUri("https://github.com/login/oauth/access_token").userInfoUri("https://api.github.com/user").scope("read:user","user:email").build();
   default->null;
  };
 }
}
