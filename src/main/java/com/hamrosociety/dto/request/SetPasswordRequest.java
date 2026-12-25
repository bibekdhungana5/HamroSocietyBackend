package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SetPasswordRequest(
        @NotBlank(message = "Phone or email is required")
        String identifier,

        @NotBlank(message = "Code is required")
        @Pattern(regexp = "[0-9]{6}", message = "Code must be 6 digits")
        String code,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
        String newPassword
) {
    // Spring prints request bodies in debug logs, so the code and password are left out
    @Override
    public String toString() {
        return "SetPasswordRequest[identifier=" + identifier + "]";
    }
}
