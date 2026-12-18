package com.zik00.shop.service.auth;

import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
public class OAuthUserService extends DefaultOAuth2UserService {
    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = super.loadUser(userRequest);
        OAuthProvider provider = OAuthProvider.from(userRequest.getClientRegistration().getRegistrationId());
        if(provider==OAuthProvider.GITHUB){
            var attributes=new java.util.HashMap<String,Object>(oauthUser.getAttributes());attributes.remove("email");
            String email=githubEmail(userRequest.getAccessToken().getTokenValue());if(email!=null)attributes.put("email",email);
            oauthUser=new org.springframework.security.oauth2.core.user.DefaultOAuth2User(oauthUser.getAuthorities(),attributes,"id");
        }
        return normalize(provider, oauthUser);
    }

    String githubEmail(String accessToken){
        try{var client=java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).followRedirects(java.net.http.HttpClient.Redirect.NEVER).build();var request=java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.github.com/user/emails")).timeout(java.time.Duration.ofSeconds(10)).header("Authorization","Bearer "+accessToken).header("Accept","application/vnd.github+json").GET().build();var response=client.send(request,java.net.http.HttpResponse.BodyHandlers.ofInputStream());try(var body=response.body()){if(response.statusCode()!=200)return null;byte[] bytes=body.readNBytes(100001);if(bytes.length>100000)return null;var root=new tools.jackson.databind.ObjectMapper().readTree(new String(bytes,java.nio.charset.StandardCharsets.UTF_8));if(!root.isArray())return null;for(var item:root)if(item.path("primary").asBoolean(false)&&item.path("verified").asBoolean(false))return item.path("email").asText("");}return null;}catch(InterruptedException e){Thread.currentThread().interrupt();return null;}catch(Exception e){return null;}
    }

    OAuth2User normalize(OAuthProvider provider, OAuth2User oauthUser) {
        if(provider==OAuthProvider.MICROSOFT){var attributes=new java.util.HashMap<String,Object>(oauthUser.getAttributes());if(attributes.get("mail") instanceof String email&&!email.isBlank())attributes.put("email",email);else attributes.remove("email");oauthUser=new org.springframework.security.oauth2.core.user.DefaultOAuth2User(oauthUser.getAuthorities(),attributes,"id");}
        if(provider==OAuthProvider.DISCORD&&!Boolean.TRUE.equals(oauthUser.getAttribute("verified")))throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"));
        if (provider == OAuthProvider.NAVER) {
            Object response = oauthUser.getAttribute("response");
            if (!"00".equals(oauthUser.getAttribute("resultcode")) || !(response instanceof java.util.Map<?,?> fields)
                    || !(fields.get("id") instanceof String id) || id.isBlank()) {
                throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"));
            }
            // Keep only the fields needed by the signup pipeline, never the response wrapper as identity.
            var attributes = new java.util.HashMap<String,Object>();
            attributes.put("id", id);
            if (fields.get("email") instanceof String email) attributes.put("email", email);
            oauthUser = new org.springframework.security.oauth2.core.user.DefaultOAuth2User(oauthUser.getAuthorities(), attributes, "id");
        }
        Object identifier = oauthUser.getAttribute(provider.userIdentifierAttribute());
        String subject = identifier == null ? null : identifier.toString();
        if (subject == null || subject.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"));
        }
        return oauthUser;
    }
}
