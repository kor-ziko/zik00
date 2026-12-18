package com.zik00.shop.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AllowedOriginFilterTest {
    private final AllowedOriginFilter filter =
            new AllowedOriginFilter(List.of("http://localhost:5174"), List.of());

    @Test
    void rejectsProductImageWithoutOriginHeaders() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/product-images/proxy");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) -> {
            throw new AssertionError("Filter chain must not be called.");
        };

        filter.doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
    }

    @Test
    void allowsProductImageFromConfiguredFrontend() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/product-images/proxy");
        request.addHeader("Referer", "http://localhost:5174/products/b70e8ae9");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) ->
                ((MockHttpServletResponse) servletResponse).setStatus(204);

        filter.doFilter(request, response, chain);

        assertEquals(204, response.getStatus());
    }

    @Test
    void stillRejectsOtherRequestsWithoutOriginHeaders() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/mypage");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) -> {
            throw new AssertionError("Filter chain must not be called.");
        };

        filter.doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
    }

    @Test
    void allowsConfiguredQuickTunnelOriginOnly() throws Exception {
        AllowedOriginFilter filter = new AllowedOriginFilter(
                List.of("http://localhost:5174"), List.of("https://*.trycloudflare.com")
        );

        assertThat(statusAfter(filter, "https://preview.trycloudflare.com")).isEqualTo(200);
        assertThat(statusAfter(filter, "https://example.com")).isEqualTo(403);
    }

    @Test
    void allowsEximbayStatusWithoutBrowserOrigin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/payment/eximbay/status");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (ignoredRequest, ignoredResponse) -> continued.set(true));

        assertThat(continued).isTrue();
    }

    private int statusAfter(AllowedOriginFilter filter, String origin) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/product-links/resolve");
        request.addHeader("Origin", origin);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();
        FilterChain chain = (ignoredRequest, ignoredResponse) -> continued.set(true);

        filter.doFilter(request, response, chain);
        return continued.get() ? 200 : response.getStatus();
    }

    @Test void legacyApiHostIsBlockedEvenWithAllowedOriginOrCallbackPath() throws Exception {
        for(String path:List.of("/api/discovery/capabilities","/oauth2/authorization/google","/api/payment/eximbay/status")){
            var request=new MockHttpServletRequest("GET",path);request.addHeader("Host","api.zikmarket.com");request.addHeader("Origin","http://localhost:5174");var response=new MockHttpServletResponse();
            filter.doFilter(request,response,(a,b)->{throw new AssertionError("Direct API host must be blocked");});assertEquals(403,response.getStatus());
        }
    }
    @Test void legacyForwardedApiHostIsAlsoBlocked() throws Exception {
        var request=new MockHttpServletRequest("GET","/api/discovery/capabilities");request.addHeader("Host","127.0.0.1:8080");request.addHeader("X-Forwarded-Host","api.zikmarket.com");request.addHeader("Origin","http://localhost:5174");var response=new MockHttpServletResponse();
        filter.doFilter(request,response,(a,b)->{throw new AssertionError("API tunnel must be blocked");});assertEquals(403,response.getStatus());
    }
}
