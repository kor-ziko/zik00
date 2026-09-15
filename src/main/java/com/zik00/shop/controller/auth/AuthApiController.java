package com.zik00.shop.controller.auth;

import java.util.List;
import java.util.Map;
import java.time.Instant;

import com.zik00.shop.dto.auth.RegistrationDetailRequest;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.auth.RegistrationService;
import com.zik00.shop.service.auth.JwtSessionService;
import com.zik00.shop.service.auth.JwtCookieService;
import com.zik00.shop.service.auth.InvalidJwtException;
import com.zik00.shop.service.auth.OAuthLoginCompletionService;
import com.zik00.shop.service.auth.PendingOAuthRegistrationService;
import com.zik00.shop.service.auth.RegistrationTermsRequiredException;
import com.zik00.shop.service.auth.signup_mail.SignupWelcomeMailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthApiController {
    private final AuthenticatedUserService authenticatedUserService;
    private final RegistrationService registrationService;
    private final JwtSessionService jwtSessionService;
    private final JwtCookieService jwtCookieService;
    private final OAuthLoginCompletionService oAuthLoginCompletionService;
    private final PendingOAuthRegistrationService pendingRegistrationService;
    private final SignupWelcomeMailService signupWelcomeMailService;

    public AuthApiController(
            AuthenticatedUserService authenticatedUserService,
            RegistrationService registrationService,
            JwtSessionService jwtSessionService,
            JwtCookieService jwtCookieService,
            OAuthLoginCompletionService oAuthLoginCompletionService,
            PendingOAuthRegistrationService pendingRegistrationService,
            SignupWelcomeMailService signupWelcomeMailService
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.registrationService = registrationService;
        this.jwtSessionService = jwtSessionService;
        this.jwtCookieService = jwtCookieService;
        this.oAuthLoginCompletionService = oAuthLoginCompletionService;
        this.pendingRegistrationService = pendingRegistrationService;
        this.signupWelcomeMailService = signupWelcomeMailService;
    }

    @GetMapping("/session")
    public AuthSessionResponse session() {
        var user = authenticatedUserService.getCurrentUser();
        return new AuthSessionResponse(
                true,
                registrationService.isRegistrationComplete(user),
                user.getNickname(),
                user.getCountryCode()
        );
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("headerName", csrfToken.getHeaderName(), "token", csrfToken.getToken());
    }

    @PostMapping("/oauth/complete")
    public ResponseEntity<?> completeOAuthLogin(
            @RequestBody OAuthCompleteRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        try {
            OAuthLoginCompletionService.CompletionResult result =
                    oAuthLoginCompletionService.complete(request.code(), httpRequest, response);
            return ResponseEntity.ok(new OAuthCompleteResponse(
                    result.expiresAt(),
                    result.destination()
            ));
        } catch (InvalidJwtException exception) {
            jwtCookieService.clearRefreshToken(response);
            return ResponseEntity.status(401).body(new ApiErrorResponse(List.of(exception.getMessage())));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(HttpServletRequest request, HttpServletResponse response) {
        try {
            JwtSessionService.AccessSessionResult result = jwtSessionService.refresh(request, response);
            return ResponseEntity.ok(new AccessSessionResponse(result.expiresAt()));
        } catch (InvalidJwtException exception) {
            jwtCookieService.clearRefreshToken(response);
            return ResponseEntity.status(401).body(new ApiErrorResponse(List.of(exception.getMessage())));
        }
    }

    @GetMapping("/terms")
    public TermsSessionResponse registrationTerms(HttpServletRequest request) {
        var pending = pendingRegistrationService.require(request);
        return new TermsSessionResponse(pending.termsAccepted(), pending.alarmConsent());
    }

    @PostMapping("/terms")
    public ResponseEntity<Void> acceptRegistrationTerms(
            @Valid @RequestBody TermsAgreementRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        pendingRegistrationService.require(httpRequest);
        pendingRegistrationService.acceptTerms(httpRequest, response, request.alarmConsent());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/detail")
    public DetailSessionResponse registrationDetail(HttpServletRequest request) {
        pendingRegistrationService.requireTermsAccepted(request);
        return new DetailSessionResponse(true);
    }

    @PostMapping("/detail")
    public AccessSessionResponse completeRegistration(
            @Valid @RequestBody RegistrationDetailRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response
    ) {
        PendingOAuthRegistrationService.AcceptedOAuthRegistration pending =
                pendingRegistrationService.requireTermsAccepted(httpRequest);
        RegistrationService.PreparedRegistration detail = registrationService.prepareRegistration(request);
        PendingOAuthRegistrationService.AcceptedOAuthRegistration consumed =
                pendingRegistrationService.consumeTermsAccepted(httpRequest, response);
        if (!pending.account().subject().equals(consumed.account().subject())) {
            throw new InvalidJwtException("가입 요청 정보가 일치하지 않습니다. OAuth 로그인을 다시 진행해주세요.");
        }
        var user = registrationService.completeOAuthRegistration(consumed, detail);
        JwtSessionService.AccessSessionResult token = jwtSessionService.issue(user, response);
        signupWelcomeMailService.send(user);
        return new AccessSessionResponse(token.expiresAt());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> validationError(MethodArgumentNotValidException exception) {
        List<String> messages = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .distinct()
                .toList();
        return ResponseEntity.badRequest().body(new ApiErrorResponse(messages));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> invalidRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(new ApiErrorResponse(List.of(exception.getMessage())));
    }

    @ExceptionHandler(InvalidJwtException.class)
    public ResponseEntity<ApiErrorResponse> invalidRegistration(InvalidJwtException exception) {
        return ResponseEntity.status(401).body(new ApiErrorResponse(List.of(exception.getMessage())));
    }

    @ExceptionHandler(RegistrationTermsRequiredException.class)
    public ResponseEntity<ApiErrorResponse> termsRequired(RegistrationTermsRequiredException exception) {
        return ResponseEntity.status(409).body(new ApiErrorResponse(List.of(exception.getMessage())));
    }

    public record AuthSessionResponse(boolean authenticated, boolean registrationComplete, String nickname, String countryCode) {
    }

    public record AccessSessionResponse(Instant expiresAt) {
    }

    public record OAuthCompleteRequest(String code) {
    }

    public record OAuthCompleteResponse(Instant expiresAt, String destination) {
    }

    public record DetailSessionResponse(boolean pending) {
    }

    public record TermsSessionResponse(boolean accepted, boolean alarmConsent) {
    }

    public record TermsAgreementRequest(
            @AssertTrue(message = "필수 약관에 모두 동의해주세요.") boolean accepted,
            boolean alarmConsent
    ) {
    }

    public record ApiErrorResponse(List<String> messages) {
    }
}
