package com.zik00.shop.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

/** Never return provider exception text, authorization codes or credentials to the browser. */
public class OAuthLoginFailureHandler implements AuthenticationFailureHandler {
    private final WebClientOrigins origins;
    public OAuthLoginFailureHandler(WebClientOrigins origins) { this.origins = origins; }

    public static String reason(AuthenticationException exception) {
        String code = exception instanceof OAuth2AuthenticationException oauth ? oauth.getError().getErrorCode() : "";
        return switch (code) {
            case "authorization_request_not_found", "invalid_state_parameter" -> "oauth-session";
            case "access_denied" -> "oauth-denied";
            case "invalid_client", "unauthorized_client", "invalid_scope", "invalid_redirect_uri", "redirect_uri_mismatch" -> "oauth-configuration";
            case "invalid_token_response", "invalid_user_info_response", "server_error", "temporarily_unavailable" -> "oauth-provider";
            case "invalid_id_token" -> "oauth-token";
            default -> "oauth-failed";
        };
    }

    @Override public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                                  AuthenticationException exception) throws IOException {
        String reason = reason(exception);
        // Only an allowlisted category is logged; provider messages can contain private data.
        org.slf4j.LoggerFactory.getLogger(getClass()).warn("Social login failed: {}", reason);
        if (request.getSession(false) != null) request.getSession(false).invalidate();
        response.setHeader("Cache-Control", "no-store");
        response.sendRedirect(origins.clientBaseUrl() + "/login?error&reason=" + reason);
    }
}
