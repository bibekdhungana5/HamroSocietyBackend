package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateFundRequest(
        @NotBlank(message = "Fund name is required")
        @Size(max = 100, message = "Fund name can be at most 100 characters")
        String name,

        @Size(max = 255, message = "Description can be at most 255 characters")
        String description,

        @NotNull(message = "Active is required")
        Boolean active
) {
}
