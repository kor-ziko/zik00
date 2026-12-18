package com.zik00.shop.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.net.URI;
import java.util.List;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.util.PatternMatchUtils;
import org.springframework.web.filter.OncePerRequestFilter;

public class AllowedOriginFilter extends OncePerRequestFilter {
    private static final String OAUTH_AUTHORIZATION_START = "/oauth2/authorization/";
    private static final String OAUTH_CALLBACK = "/login/oauth2/code/";
    private static final String EXIMBAY_STATUS = "/api/payment/eximbay/status";
    private static final String EXIMBAY_RETURN = "/api/payment/eximbay/return";
    private static final byte[] FORBIDDEN_RESPONSE =
            "{\"message\":\"허용되지 않은 요청 출처입니다.\"}".getBytes(StandardCharsets.UTF_8);

    private final Set<String> allowedOrigins;
    private final List<String> allowedOriginPatterns;

    public AllowedOriginFilter(Collection<String> allowedOrigins, Collection<String> allowedOriginPatterns) {
        this.allowedOrigins = Set.copyOf(allowedOrigins);
        this.allowedOriginPatterns = List.copyOf(allowedOriginPatterns);
        if (this.allowedOrigins.isEmpty()) {
            throw new IllegalArgumentException("At least one web client origin is required.");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!isBlockedApiHost(request) && (path.startsWith(OAUTH_AUTHORIZATION_START)
                || path.startsWith(OAUTH_CALLBACK)
                || path.equals(EXIMBAY_STATUS)
                || path.equals(EXIMBAY_RETURN)
                || comesFromAllowedOrigin(request))) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentLength(FORBIDDEN_RESPONSE.length);
        response.setHeader("Cache-Control", "no-store");
        response.getOutputStream().write(FORBIDDEN_RESPONSE);
    }

    private boolean isBlockedApiHost(HttpServletRequest request) {
        // The browser applications proxy through their own hosts. Do not expose
        // this backend through the legacy public API tunnel hostname.
        for (String value : new String[]{request.getServerName(),request.getHeader("Host"),request.getHeader("X-Forwarded-Host")}) {
            if (value == null) continue;
            for (String host : value.split(",")) {
                host=host.strip().toLowerCase(java.util.Locale.ROOT);
                if(host.equals("api.zikmarket.com") || host.startsWith("api.zikmarket.com:")) return true;
            }
        }
        return false;
    }

    private boolean comesFromAllowedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin != null) {
            return isAllowed(origin);
        }

        String referer = request.getHeader("Referer");
        if (referer == null) {
            return false;
        }
        try {
            URI uri = URI.create(referer);
            String refererOrigin = uri.getScheme() + "://" + uri.getRawAuthority();
            return isAllowed(refererOrigin);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isAllowed(String origin) {
        return allowedOrigins.contains(origin)
                || allowedOriginPatterns.stream().anyMatch(pattern -> PatternMatchUtils.simpleMatch(pattern, origin));
    }
}
