package com.deliverylog.util;

import com.deliverylog.exception.ApiException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;

/** Shared validation, CSV safety, and cryptographic helpers enforced at DTO and service boundaries. */
public final class InputValidationUtil {

    public static final String PHONE_REGEX = "^\\s*[0-9]{10}\\s*$";
    public static final String PHONE_MESSAGE = "Phone number must be exactly 10 numeric digits";

    public static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,100}$";
    public static final String PASSWORD_MESSAGE =
            "Password must be 8-100 characters and include uppercase, lowercase, and numeric characters";

    public static final long MAX_IMAGE_BYTES = 2L * 1024 * 1024;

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

    /** Validates magic bytes (JPEG/PNG) and decodes image dimensions to defeat extension/MIME spoofing. */
    public static String detectAndVerifyImageContentType(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded image file is empty");
        }
        if (bytes.length > MAX_IMAGE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image size must not exceed 2 MB");
        }

        String mimeType;
        if (isJpeg(bytes)) {
            mimeType = "image/jpeg";
        } else if (isPng(bytes)) {
            mimeType = "image/png";
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Unsupported file format. Only valid JPG, JPEG, and PNG images are allowed");
        }

        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Uploaded file is not a valid readable JPG or PNG image");
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Uploaded file is corrupted or not a valid image");
        }
        return mimeType;
    }

    /** Validates base64 data URL delivery proof images via size + JPEG/PNG magic-byte inspection. */
    public static String validateAndNormalizeImageDataUrl(String dataUrl) {
        if (dataUrl == null || dataUrl.isBlank()) {
            return null;
        }
        String trimmed = dataUrl.trim();
        if (!trimmed.startsWith("data:image/") || !trimmed.contains(";base64,")) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Delivery proof photo must be a valid base64 PNG or JPEG image");
        }
        int commaIdx = trimmed.indexOf(",");
        String base64Part = trimmed.substring(commaIdx + 1);
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64Part);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid base64 encoding in delivery proof photo");
        }
        String mimeType = detectAndVerifyImageContentType(decoded);
        return "data:" + mimeType + ";base64," + base64Part;
    }

    /** Neutralizes CSV spreadsheet formula injection (=, +, -, @, tab, CR) and quotes RFC-4180 cells. */
    public static String csvSafeCell(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value.replace("\r", " ").replace("\n", " ");
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t') {
                sanitized = "'" + sanitized;
            }
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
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

    private static boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
    }
}
