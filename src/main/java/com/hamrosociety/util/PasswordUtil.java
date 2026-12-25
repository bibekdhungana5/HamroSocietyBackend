package com.hamrosociety.util;

import com.hamrosociety.exception.ApiException;

import java.nio.charset.StandardCharsets;

public final class PasswordUtil {

    private static final int BCRYPT_MAX_BYTES = 72;

    private PasswordUtil() {
    }

    /** BCrypt reads only 72 bytes, and one Nepali letter is 3 bytes. */
    public static void checkLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw ApiException.badRequest("Password is too long. Please use a shorter one");
        }
    }
}
