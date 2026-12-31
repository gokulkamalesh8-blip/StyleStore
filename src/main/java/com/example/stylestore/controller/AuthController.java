package com.example.stylestore.controller;

import com.example.stylestore.dto.AuthDtos.*;
import com.example.stylestore.entity.User;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.security.LoginRateLimiter;
import com.example.stylestore.service.AuthService;
import com.example.stylestore.service.SecurityAuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final LoginRateLimiter rateLimiter;
    private final SecurityAuditService auditService;

    @Value("${app.cookie.secure:false}")
    private boolean secureCookie;

    public AuthController(
            AuthService authService,
            UserRepository userRepository,
            LoginRateLimiter rateLimiter,
            SecurityAuditService auditService) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.rateLimiter = rateLimiter;
        this.auditService = auditService;
    }

    private ResponseCookie buildJwtCookie(String token, long maxAgeSeconds) {
        return ResponseCookie.from("stylestore_jwt", token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }

    private ResponseCookie buildClearCsrfCookie() {
        return ResponseCookie.from("XSRF-TOKEN", "")
                .httpOnly(false)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest req,
            HttpServletRequest httpReq) {
        AuthResponse res = authService.register(req);
        auditService.recordEvent(
                "USER_REGISTERED",
                req.email(),
                "ROLE_CUSTOMER",
                httpReq.getRemoteAddr(),
                "/api/auth/register",
                "POST",
                201,
                "New patron registered successfully"
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(res);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest req,
            HttpServletRequest httpReq) {
        String clientIp = httpReq.getRemoteAddr();

        // 1. Rate Limiting Check
        if (rateLimiter.isBlocked(clientIp)) {
            long remaining = rateLimiter.getRemainingLockoutSeconds(clientIp);
            auditService.recordEvent(
                    "RATE_LIMIT_BLOCKED",
                    req.email(),
                    "ANONYMOUS",
                    clientIp,
                    "/api/auth/login",
                    "POST",
                    429,
                    "Too many failed attempts. Locked out for " + remaining + " seconds."
            );
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of(
                    "error", "RATE_LIMIT_EXCEEDED",
                    "message", "Too many failed login attempts. Account temporarily locked for security. Please retry in " + remaining + " seconds.",
                    "retryAfterSeconds", remaining
            ));
        }

        try {
            AuthResponse response = authService.login(req);
            rateLimiter.recordSuccess(clientIp);
            auditService.recordEvent(
                    "LOGIN_SUCCESS",
                    req.email(),
                    response.user() != null ? response.user().role() : "ROLE_CUSTOMER",
                    clientIp,
                    "/api/auth/login",
                    "POST",
                    200,
                    "Authentication successful via JWT & BCrypt"
            );
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, buildJwtCookie(response.token(), 86400).toString())
                    .header(HttpHeaders.SET_COOKIE, buildClearCsrfCookie().toString())
                    .body(response);
        } catch (org.springframework.web.server.ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            rateLimiter.recordFailure(clientIp);
            auditService.recordEvent(
                    "LOGIN_FAILURE",
                    req.email(),
                    "ANONYMOUS",
                    clientIp,
                    "/api/auth/login",
                    "POST",
                    401,
                    "Invalid credentials provided: " + e.getMessage()
            );
            throw e;
        }
    }

    @GetMapping("/verify")
    public ResponseEntity<Map<String, String>> verifyEmail(@RequestParam("token") String token) {
        authService.verifyEmail(token);
        return ResponseEntity.ok(Map.of("message", "Email verified successfully"));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Map<String, String>> resendVerification(
            @Valid @RequestBody ForgotPasswordRequest req,
            HttpServletRequest httpReq) {
        String rateKey = "resend:" + httpReq.getRemoteAddr();
        if (rateLimiter.isBlocked(rateKey)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("message", "Too many verification email requests. Please wait before trying again."));
        }
        rateLimiter.recordFailure(rateKey);
        authService.resendVerification(req.email());
        return ResponseEntity.ok(Map.of("message", "If an unverified account exists, a verification email has been sent."));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req.email());
        return ResponseEntity.ok(Map.of("message", "If an account exists, a password reset link has been dispatched."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully. You can now sign in."));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, buildJwtCookie("", 0).toString())
                .header(HttpHeaders.SET_COOKIE, buildClearCsrfCookie().toString())
                .body(Map.of("message", "Signed out successfully"));
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummary> getCurrentUser(@AuthenticationPrincipal AppUserDetails me) {
        if (me == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User user = userRepository.findById(me.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()));
    }
}
