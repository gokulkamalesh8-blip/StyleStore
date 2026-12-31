package com.example.stylestore.service;

import com.example.stylestore.dto.AuthDtos.*;
import com.example.stylestore.entity.EmailToken;
import com.example.stylestore.entity.User;
import com.example.stylestore.repository.EmailTokenRepository;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService unit tests")
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock EmailTokenRepository emailTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock EmailService emailService;

    @InjectMocks AuthService authService;

    private User existingUser;

    @BeforeEach
    void setUp() {
        existingUser = new User();
        existingUser.setId(1L);
        existingUser.setName("Arjun Sharma");
        existingUser.setEmail("arjun@example.com");
        existingUser.setPassword("$2a$10$hashedPassword");
        existingUser.setRole("ROLE_CUSTOMER");
        existingUser.setVerified(true);
    }

    // ── register ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("register — new email saves unverified user, hashes token, and does not issue JWT")
    void register_newEmail_success() {
        RegisterRequest req = new RegisterRequest("Arjun Sharma", "arjun@example.com", "Password1@");
        when(userRepository.existsByEmail("arjun@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password1@")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(emailTokenRepository.save(any(EmailToken.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(any(), any());

        AuthResponse response = authService.register(req);

        assertThat(response.token()).isNull();
        assertThat(response.user().email()).isEqualTo("arjun@example.com");
        verify(userRepository).save(argThat(u -> !u.isVerified()));
        verify(emailTokenRepository).save(argThat(t ->
                "VERIFY_EMAIL".equals(t.getType()) && t.getToken().matches("^[0-9a-f]{64}$")));
        verify(emailService).sendVerificationEmail(eq("arjun@example.com"), any());
        verify(jwtTokenProvider, never()).generateToken(any(), any(), any());
    }

    @Test
    @DisplayName("register — duplicate email throws IllegalArgumentException")
    void register_duplicateEmail_throws() {
        RegisterRequest req = new RegisterRequest("Arjun Sharma", "arjun@example.com", "Password1@");
        when(userRepository.existsByEmail("arjun@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register — email is normalized to lowercase")
    void register_emailNormalized() {
        RegisterRequest req = new RegisterRequest("Test User", "TEST@EXAMPLE.COM", "Password1@");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(emailTokenRepository.save(any())).thenReturn(null);
        doNothing().when(emailService).sendVerificationEmail(any(), any());

        AuthResponse resp = authService.register(req);

        assertThat(resp.user().email()).isEqualTo("test@example.com");
        assertThat(resp.token()).isNull();
    }

    // ── login ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("login — correct credentials returns JWT")
    void login_correctCredentials_success() {
        LoginRequest req = new LoginRequest("arjun@example.com", "Password1@");
        when(userRepository.findByEmail("arjun@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("Password1@", "$2a$10$hashedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken(1L, "arjun@example.com", "ROLE_CUSTOMER")).thenReturn("jwt-token");

        AuthResponse response = authService.login(req);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().name()).isEqualTo("Arjun Sharma");
    }

    @Test
    @DisplayName("login — wrong password throws BadCredentialsException")
    void login_wrongPassword_throws() {
        LoginRequest req = new LoginRequest("arjun@example.com", "wrong");
        when(userRepository.findByEmail("arjun@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("wrong", "$2a$10$hashedPassword")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("login — unverified user is rejected without JWT")
    void login_unverifiedUser_throws() {
        existingUser.setVerified(false);
        LoginRequest req = new LoginRequest("arjun@example.com", "Password1@");
        when(userRepository.findByEmail("arjun@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("Password1@", "$2a$10$hashedPassword")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("verify your email");
        verify(jwtTokenProvider, never()).generateToken(any(), any(), any());
    }

    @Test
    @DisplayName("verifyEmail — valid token verifies user and deletes token (single-use)")
    void verifyEmail_validToken_succeeds() {
        existingUser.setVerified(false);
        String rawToken = "valid-raw-token-123";
        String hash = com.example.stylestore.security.GuestOrderTokenService.hashToken(rawToken);
        EmailToken tokenEntity = new EmailToken(existingUser, hash, "VERIFY_EMAIL", 60);
        when(emailTokenRepository.findByTokenAndType(hash, "VERIFY_EMAIL")).thenReturn(Optional.of(tokenEntity));

        authService.verifyEmail(rawToken);

        assertThat(existingUser.isVerified()).isTrue();
        verify(userRepository).save(existingUser);
        verify(emailTokenRepository).delete(tokenEntity);
    }

    @Test
    @DisplayName("verifyEmail — expired token throws IllegalArgumentException")
    void verifyEmail_expiredToken_throws() {
        String rawToken = "expired-raw-token";
        String hash = com.example.stylestore.security.GuestOrderTokenService.hashToken(rawToken);
        EmailToken tokenEntity = new EmailToken(existingUser, hash, "VERIFY_EMAIL", -5);
        when(emailTokenRepository.findByTokenAndType(hash, "VERIFY_EMAIL")).thenReturn(Optional.of(tokenEntity));

        assertThatThrownBy(() -> authService.verifyEmail(rawToken))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("expired");
    }

    @Test
    @DisplayName("resendVerification — replaces old token for unverified user and ignores unknown/verified")
    void resendVerification_behavesSafely() {
        existingUser.setVerified(false);
        when(userRepository.findByEmail("arjun@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        authService.resendVerification("arjun@example.com");
        verify(emailTokenRepository).deleteByUserIdAndType(1L, "VERIFY_EMAIL");
        verify(emailTokenRepository).save(argThat(t -> "VERIFY_EMAIL".equals(t.getType()) && t.getToken().matches("^[0-9a-f]{64}$")));
        verify(emailService).sendVerificationEmail(eq("arjun@example.com"), any());

        authService.resendVerification("unknown@example.com");
        verifyNoMoreInteractions(emailService);
    }

    @Test
    @DisplayName("login — unknown email throws BadCredentialsException")
    void login_unknownEmail_throws() {
        LoginRequest req = new LoginRequest("nobody@example.com", "Password1@");
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class);
    }
}
