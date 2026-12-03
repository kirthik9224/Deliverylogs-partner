package com.deliverylog;

import static org.junit.jupiter.api.Assertions.*;

import com.deliverylog.exception.ApiException;
import com.deliverylog.util.InputValidationUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class InputValidationUtilTest {

    @Test
    void acceptsValidTenDigitPhoneNumbersAndTrimsOuterWhitespace() {
        assertEquals("9876543210", InputValidationUtil.normalizeAndValidatePhone("9876543210"));
        assertEquals("9876543210", InputValidationUtil.normalizeAndValidatePhone("  9876543210  "));
    }

    @Test
    void rejectsInvalidPhoneNumbers() {
        String[] invalid = {
            "987654321",     // 9 digits
            "98765432101",   // 11 digits
            "98765abc10",    // letters
            "98765@3210",    // special characters
            "98765 3210",    // internal space
            "+919876543210", // prefix symbol + extra digits
            "",              // empty
            "   ",           // whitespace only
            null
        };
        for (String candidate : invalid) {
            ApiException ex = assertThrows(ApiException.class,
                    () -> InputValidationUtil.normalizeAndValidatePhone(candidate),
                    "Expected rejection for input: " + candidate);
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        }
    }
}
