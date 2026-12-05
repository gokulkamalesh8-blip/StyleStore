package com.example.stylestore.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AuthDtos {

    private static final String STRONG_PASSWORD_REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,}$";
    private static final String STRONG_PASSWORD_MSG =
            "Password must be at least 8 characters with uppercase, lowercase, number, and special character";

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record RegisterRequest(
            @NotBlank(message = "Name is required") String name,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
            @NotBlank(message = "Password is required")
            @Pattern(regexp = STRONG_PASSWORD_REGEX, message = STRONG_PASSWORD_MSG)
            String password
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}

    public record UserSummary(
            Long id,
            String name,
            String email,
            String role
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "Token is required") String token,
            @NotBlank(message = "New password is required")
            @Pattern(regexp = STRONG_PASSWORD_REGEX, message = STRONG_PASSWORD_MSG)
            String newPassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String oldPassword,
            @NotBlank(message = "New password is required")
            @Pattern(regexp = STRONG_PASSWORD_REGEX, message = STRONG_PASSWORD_MSG)
            String newPassword
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Name is required") String name,
            String phone
    ) {}
}
