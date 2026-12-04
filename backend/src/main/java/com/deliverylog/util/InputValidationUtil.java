package com.deliverylog.util;

import com.deliverylog.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.http.HttpStatus;

/** Shared validation and cryptographic helpers enforced at both DTO and service boundaries. */
public final class InputValidationUtil {

    public static final String PHONE_REGEX = "^\\s*[0-9]{10}\\s*$";
    public static final String PHONE_MESSAGE = "Phone number must be exactly 10 numeric digits";

    public static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,100}$";
    public static final String PASSWORD_MESSAGE =
            "Password must be 8-100 characters and include uppercase, lowercase, and numeric characters";

    private InputValidationUtil() {}

    /** Trims outer whitespace and requires an exact 10-digit numeric phone number. */
    public static String normalizeAndValidatePhone(String rawPhone) {
        if (rawPhone == null || rawPhone.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        String trimmed = rawPhone.trim();
        if (!trimmed.matches("^[0-9]{10}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, PHONE_MESSAGE);
        }
        return trimmed;
    }

    /** Requires >= 8 characters with uppercase, lowercase, and numeric characters. */
    public static void validateStrongPassword(String password) {
        if (password == null || !password.matches(PASSWORD_REGEX)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, PASSWORD_MESSAGE);
        }
    }

    /** Computes a lowercase hex SHA-256 digest for token persistence without storing raw tokens. */
    public static String sha256Hex(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
