package com.example.stylestore.service;

import com.example.stylestore.dto.AuthDtos.*;
import com.example.stylestore.entity.EmailToken;
import com.example.stylestore.entity.User;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.EmailTokenRepository;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.security.GuestOrderTokenService;
import com.example.stylestore.security.JwtTokenProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final EmailTokenRepository emailTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final EmailService emailService;

    public AuthService(
            UserRepository userRepository,
            EmailTokenRepository emailTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            EmailService emailService) {
        this.userRepository = userRepository;
        this.emailTokenRepository = emailTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.emailService = emailService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email().trim().toLowerCase())) {
            throw new IllegalArgumentException("An account with this email already exists");
        }

        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setRole("ROLE_CUSTOMER");
        user.setVerified(false);

        User savedUser = userRepository.save(user);

        // Generate cryptographically random verification token and store only its SHA-256 hash
        String verifyToken = GuestOrderTokenService.generateRawToken();
        emailTokenRepository.save(new EmailToken(savedUser, GuestOrderTokenService.hashToken(verifyToken), "VERIFY_EMAIL", 1440));
        emailService.sendVerificationEmail(savedUser.getEmail(), verifyToken);

        return new AuthResponse(null, new UserSummary(savedUser.getId(), savedUser.getName(), savedUser.getEmail(), savedUser.getRole()));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.email().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!user.isVerified()) {
            throw new BadCredentialsException("Please verify your email address before signing in.");
        }

        String jwt = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(jwt, new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()));
    }

    @Transactional
    public void verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new ResourceNotFoundException("Invalid or expired verification token");
        }
        String tokenHash = GuestOrderTokenService.hashToken(token.trim());
        EmailToken emailToken = emailTokenRepository.findByTokenAndType(tokenHash, "VERIFY_EMAIL")
                .orElseThrow(() -> new ResourceNotFoundException("Invalid or expired verification token"));

        if (emailToken.isExpired()) {
            throw new IllegalArgumentException("Verification token has expired");
        }

        User user = emailToken.getUser();
        user.setVerified(true);
        userRepository.save(user);
        emailTokenRepository.delete(emailToken);
    }

    @Transactional
    public void resendVerification(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        userRepository.findByEmail(email.trim().toLowerCase()).ifPresent(user -> {
            if (!user.isVerified()) {
                emailTokenRepository.deleteByUserIdAndType(user.getId(), "VERIFY_EMAIL");
                String verifyToken = GuestOrderTokenService.generateRawToken();
                emailTokenRepository.save(new EmailToken(user, GuestOrderTokenService.hashToken(verifyToken), "VERIFY_EMAIL", 1440));
                emailService.sendVerificationEmail(user.getEmail(), verifyToken);
            }
        });
    }

    @Transactional
    public void forgotPassword(String email) {
        userRepository.findByEmail(email.trim().toLowerCase()).ifPresent(user -> {
            emailTokenRepository.deleteByUserIdAndType(user.getId(), "RESET_PASSWORD");
            String resetToken = UUID.randomUUID().toString();
            emailTokenRepository.save(new EmailToken(user, resetToken, "RESET_PASSWORD", 60));
            emailService.sendPasswordResetEmail(user.getEmail(), resetToken);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        EmailToken emailToken = emailTokenRepository.findByTokenAndType(req.token(), "RESET_PASSWORD")
                .orElseThrow(() -> new ResourceNotFoundException("Invalid or expired reset token"));

        if (emailToken.isExpired()) {
            throw new IllegalArgumentException("Password reset token has expired");
        }

        User user = emailToken.getUser();
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        emailTokenRepository.delete(emailToken);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(req.oldPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password does not match");
        }

        user.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }
}
