package com.deliverylog.util;

import com.deliverylog.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Shared validation helpers enforced at both DTO and service boundaries. */
public final class InputValidationUtil {

    public static final String PHONE_REGEX = "^\\s*[0-9]{10}\\s*$";
    public static final String PHONE_MESSAGE = "Phone number must be exactly 10 numeric digits";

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
}
