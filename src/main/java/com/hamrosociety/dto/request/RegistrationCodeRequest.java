package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RegistrationCodeRequest(
        @NotBlank(message = "Phone is required")
        String phone,

        @NotBlank(message = "Email is required")
        String email
) {
}
