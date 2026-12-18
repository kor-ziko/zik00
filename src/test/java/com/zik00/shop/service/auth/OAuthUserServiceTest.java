package com.zik00.shop.service.auth;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import static org.assertj.core.api.Assertions.*;

class OAuthUserServiceTest {
 @org.junit.jupiter.api.Test void microsoftUsesGraphMailAndDiscordRequiresVerifiedEmail(){
  var microsoft=new org.springframework.security.oauth2.core.user.DefaultOAuth2User(java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("USER")),java.util.Map.of("id","stable-id","mail","member@example.com"),"id");
  org.assertj.core.api.Assertions.assertThat(new OAuthUserService().normalize(OAuthProvider.MICROSOFT,microsoft).getAttribute("email").toString()).isEqualTo("member@example.com");
  var discord=new org.springframework.security.oauth2.core.user.DefaultOAuth2User(microsoft.getAuthorities(),java.util.Map.of("id","stable-id","email","member@example.com","verified",false),"id");
  org.assertj.core.api.Assertions.assertThatThrownBy(()->new OAuthUserService().normalize(OAuthProvider.DISCORD,discord)).isInstanceOf(org.springframework.security.oauth2.core.OAuth2AuthenticationException.class);
 }
    private DefaultOAuth2User wrapped(Map<String,Object> attributes){return new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_USER")),attributes,"response");}
    @Test void naverUsesNestedStableIdAndEmailWithoutCollectingUnneededProfileFields(){
        var raw=wrapped(Map.of("resultcode","00","response",Map.of("id","stable-id","email","test@example.com","mobile","PRIVATE")));
        var user=new OAuthUserService().normalize(OAuthProvider.NAVER,raw);
        var profile=new OAuthProfileExtractor().extract(new OAuth2AuthenticationToken(user,user.getAuthorities(),"naver"));
        assertThat(user.getName()).isEqualTo("stable-id");
        assertThat(profile.loginId()).isEqualTo("naver:stable-id");
        assertThat(profile.email()).isEqualTo("test@example.com");
        assertThat(user.getAttributes()).doesNotContainKeys("mobile","response");
    }
    @Test void missingEmailDoesNotInventAnAddress(){
        var user=new OAuthUserService().normalize(OAuthProvider.NAVER,wrapped(Map.of("resultcode","00","response",Map.of("id","id"))));
        assertThat(new OAuthProfileExtractor().extract(new OAuth2AuthenticationToken(user,user.getAuthorities(),"naver")).hasValidEmail()).isFalse();
    }
    @Test void malformedOrFailedNaverProfileIsRejected(){
        for(var fields:List.of(Map.<String,Object>of("resultcode","00","response",Map.of("email","test@example.com")),Map.<String,Object>of("resultcode","024","response",Map.of("id","id"))))
            assertThatThrownBy(()->new OAuthUserService().normalize(OAuthProvider.NAVER,wrapped(fields))).isInstanceOf(OAuth2AuthenticationException.class);
    }
}
