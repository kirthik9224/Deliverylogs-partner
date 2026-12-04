package com.deliverylog.dto;

import com.deliverylog.util.InputValidationUtil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = InputValidationUtil.PHONE_REGEX, message = InputValidationUtil.PHONE_MESSAGE)
        String mobileNumber,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = InputValidationUtil.PASSWORD_MESSAGE)
        @Pattern(regexp = InputValidationUtil.PASSWORD_REGEX, message = InputValidationUtil.PASSWORD_MESSAGE)
        String password,

        @NotBlank(message = "Vehicle type is required")
        String vehicleType,

        @NotBlank(message = "Vehicle number is required")
        String vehicleNumber,

        String licenseNumber,
        String city,
        String deliveryZone
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email or mobile number is required")
        String identifier,

        @NotBlank(message = "Password is required")
        String password,

        boolean rememberMe
    ) {}

    public record RefreshRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
    ) {}

    public record ForgotPasswordRequest(
        @NotBlank(message = "Email or mobile number is required")
        String identifier
    ) {}

    public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is required")
        String token,
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = InputValidationUtil.PASSWORD_MESSAGE)
        @Pattern(regexp = InputValidationUtil.PASSWORD_REGEX, message = InputValidationUtil.PASSWORD_MESSAGE)
        String newPassword
    ) {}

    public record LogoutRequest(String refreshToken) {}

    public record AdminResetTokenResponse(
        String resetToken,
        LocalDateTime expiresAt,
        String message
    ) {}

    public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        PartnerDtos.ProfileResponse user
    ) {}

    public record MessageResponse(String message) {}
}
