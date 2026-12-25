package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Phone or email is required")
        String identifier,

        @NotBlank(message = "Password is required")
        String password
) {
    // Spring prints request bodies in debug logs, so the password is left out
    @Override
    public String toString() {
        return "LoginRequest[identifier=" + identifier + "]";
    }
}
