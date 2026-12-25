package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;

public record IdentifierRequest(
        @NotBlank(message = "Phone or email is required")
        String identifier
) {
}
