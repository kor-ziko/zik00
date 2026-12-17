package com.zik00.shop.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.client.endpoint.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.endpoint.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.http.MediaType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class NaverLoginProtocolTest {
    private ClientRegistration registration(){return ClientRegistration.withRegistrationId("naver").clientId("TEST-ID").clientSecret("TEST-SECRET")
        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST).authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri("https://client.zikmarket.com/login/oauth2/code/naver").authorizationUri("https://nid.naver.com/oauth2.0/authorize")
        .tokenUri("https://nid.naver.com/oauth2.0/token").userInfoUri("https://openapi.naver.com/v1/nid/me").userNameAttributeName("response").build();}
    @Test void naverAuthorizationHasStateWithoutUnsupportedPkce(){
        var resolver=new OAuthReauthenticationRequestResolver(new InMemoryClientRegistrationRepository(registration()));
        var request=new MockHttpServletRequest("GET","/oauth2/authorization/naver");request.setServletPath("/oauth2/authorization/naver");
        var authorization=resolver.resolve(request);
        assertThat(authorization.getState()).isNotBlank();
        assertThat(authorization.getRedirectUri()).isEqualTo("https://client.zikmarket.com/login/oauth2/code/naver");
        assertThat(authorization.getAdditionalParameters()).doesNotContainKey("code_challenge");
    }
    @Test void tokenExchangeIncludesOriginalStateAndPostCredentials(){
        var config=mock(SecurityConfig.class);when(config.authorizationCodeTokenResponseClient()).thenCallRealMethod();
        var client=config.authorizationCodeTokenResponseClient();
        var builder=RestClient.builder().messageConverters(converters->{converters.clear();converters.add(new FormHttpMessageConverter());converters.add(new OAuth2AccessTokenResponseHttpMessageConverter());});
        var server=MockRestServiceServer.bindTo(builder).build();client.setRestClient(builder.build());
        server.expect(requestTo("https://nid.naver.com/oauth2.0/token"))
            .andExpect(content().formDataContains(java.util.Map.of("state","TEST-STATE","code","TEST-CODE","client_id","TEST-ID","client_secret","TEST-SECRET")))
            .andRespond(withSuccess("{\"access_token\":\"TEST-TOKEN\",\"token_type\":\"bearer\",\"expires_in\":3600}",MediaType.APPLICATION_JSON));
        var request=OAuth2AuthorizationRequest.authorizationCode().authorizationUri("https://nid.naver.com/oauth2.0/authorize").clientId("TEST-ID").redirectUri(registration().getRedirectUri()).state("TEST-STATE").build();
        var response=OAuth2AuthorizationResponse.success("TEST-CODE").state("TEST-STATE").redirectUri(registration().getRedirectUri()).build();
        assertThat(client.getTokenResponse(new OAuth2AuthorizationCodeGrantRequest(registration(),new OAuth2AuthorizationExchange(request,response))).getAccessToken().getTokenValue()).isEqualTo("TEST-TOKEN");server.verify();
    }
}
