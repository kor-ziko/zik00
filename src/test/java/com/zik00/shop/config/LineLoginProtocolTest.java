package com.zik00.shop.config;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import com.zik00.shop.service.integrations.ConnectedServiceSettings;
import java.util.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.core.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class LineLoginProtocolTest {
 static final String SECRET="0123456789abcdef0123456789abcdef";
 ClientRegistration registration(){return ClientRegistration.withRegistrationId("line").clientId("LINE-TEST-ID").clientSecret(SECRET).clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST).authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).scope("openid","profile","email").redirectUri("https://client.zikmarket.com/login/oauth2/code/line").authorizationUri("https://access.line.me/oauth2/v2.1/authorize").tokenUri("https://api.line.me/oauth2/v2.1/token").userInfoUri("https://api.line.me/oauth2/v2.1/userinfo").userNameAttributeName("sub").issuerUri("https://access.line.me").build();}
 @Test void lineAuthorizationUsesPkceStateNonceAndEmail(){var resolver=new OAuthReauthenticationRequestResolver(new InMemoryClientRegistrationRepository(registration()));var request=new MockHttpServletRequest("GET","/oauth2/authorization/line");request.setServletPath("/oauth2/authorization/line");var result=resolver.resolve(request);assertThat(result.getState()).isNotBlank();assertThat(result.getScopes()).contains("openid","email");assertThat(result.getAdditionalParameters()).containsKeys("code_challenge","nonce");assertThat(result.getRedirectUri()).endsWith("/login/oauth2/code/line");}
 String token(String issuer,String audience)throws Exception{var now=Instant.now();var signed=new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),new JWTClaimsSet.Builder().issuer(issuer).audience(audience).subject("TEST-SUB").issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(120))).claim("email","line@example.test").build());signed.sign(new MACSigner(SECRET));return signed.serialize();}
 @Test void lineSignatureIssuerAndAudienceAreValidated()throws Exception{var config=new SecurityConfig(null,null,null,null,null,null,null,null);var settings=mock(ConnectedServiceSettings.class);when(settings.revision()).thenReturn("test");var decoder=config.idTokenDecoderFactory(settings).createDecoder(registration());assertThat(decoder.decode(token("https://access.line.me","LINE-TEST-ID")).getSubject()).isEqualTo("TEST-SUB");String wrongIssuer=token("https://evil.test","LINE-TEST-ID"),wrongAudience=token("https://access.line.me","OTHER");assertThatThrownBy(()->decoder.decode(wrongIssuer)).isInstanceOf(org.springframework.security.oauth2.jwt.JwtException.class);assertThatThrownBy(()->decoder.decode(wrongAudience)).isInstanceOf(org.springframework.security.oauth2.jwt.JwtException.class);}
}
