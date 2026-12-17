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
        return normalize(provider, oauthUser);
    }

    OAuth2User normalize(OAuthProvider provider, OAuth2User oauthUser) {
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
