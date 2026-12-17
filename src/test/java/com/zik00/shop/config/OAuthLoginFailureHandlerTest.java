package com.zik00.shop.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import static org.assertj.core.api.Assertions.*;

class OAuthLoginFailureHandlerTest {
    @Test void sessionFailureClearsSessionAndNeverReturnsProviderSecrets() throws Exception {
        var origins=new WebClientOrigins("https://client.zikmarket.com","https://admin.zikmarket.com","");
        var request=new MockHttpServletRequest();var session=request.getSession();
        var response=new MockHttpServletResponse();
        new OAuthLoginFailureHandler(origins).onAuthenticationFailure(request,response,
                new OAuth2AuthenticationException(new OAuth2Error("authorization_request_not_found","secret-token",null)));
        assertThat(response.getRedirectedUrl()).isEqualTo("https://client.zikmarket.com/login?error&reason=oauth-session");
        assertThat(response.getContentAsString()).doesNotContain("secret-token");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(((org.springframework.mock.web.MockHttpSession)session).isInvalid()).isTrue();
    }
    @Test void errorCategoriesAreAllowlisted() {
        for(String code:java.util.List.of("invalid_client","invalid_scope","redirect_uri_mismatch"))assertThat(reason(code)).isEqualTo("oauth-configuration");
        assertThat(reason("access_denied")).isEqualTo("oauth-denied");
        assertThat(reason("invalid_id_token")).isEqualTo("oauth-token");
        assertThat(reason("invalid_token_response")).isEqualTo("oauth-provider");
        assertThat(reason("arbitrary-private-message")).isEqualTo("oauth-failed");
    }
    private String reason(String code){return OAuthLoginFailureHandler.reason(new OAuth2AuthenticationException(new OAuth2Error(code)));}
}
