package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectRequest(
        @NotBlank(message = "Reason is required")
        @Size(max = 500, message = "Reason can be at most 500 characters")
        String reason
) {
}
