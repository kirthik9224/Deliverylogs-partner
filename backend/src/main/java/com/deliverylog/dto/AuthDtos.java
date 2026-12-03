package com.deliverylog.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Invalid mobile number")
        String mobileNumber,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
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

    public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        PartnerDtos.ProfileResponse user
    ) {}

    public record MessageResponse(String message) {}
}
