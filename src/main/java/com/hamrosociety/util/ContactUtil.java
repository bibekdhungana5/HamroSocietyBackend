package com.hamrosociety.util;

import com.hamrosociety.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.Locale;
import java.util.regex.Pattern;

/** Keeps phone and email in one format everywhere: 10-digit phone without +977, email in lowercase. */
public final class ContactUtil {

    private static final Pattern PHONE = Pattern.compile("[0-9]{10}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final Pattern COUNTRY_CODE = Pattern.compile("^(\\+|00)?977(?=[0-9]{10}$)");

    private ContactUtil() {
    }

    public static boolean isEmail(String identifier) {
        return identifier != null && identifier.contains("@");
    }

    /** The identifier can be a phone or an email. */
    public static String normalizeIdentifier(String identifier) {
        return isEmail(identifier) ? normalizeEmail(identifier) : normalizePhone(identifier);
    }

    public static String normalizePhone(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("[\\s()-]", "");
        digits = COUNTRY_CODE.matcher(digits).replaceFirst("");
        if (!PHONE.matcher(digits).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid 10-digit phone number or an email");
        }
        return digits;
    }

    public static String normalizeEmail(String email) {
        String value = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(value).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid email address");
        }
        return value;
    }

    /** ram.sharma@gmail.com -> r***@gmail.com */
    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.charAt(0) + "***" + email.substring(email.indexOf('@'));
    }
}
