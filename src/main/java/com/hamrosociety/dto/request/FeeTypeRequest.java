package com.hamrosociety.dto.request;

import com.hamrosociety.enums.FeeFrequency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record FeeTypeRequest(
        @NotBlank(message = "Fee name is required")
        @Size(max = 100, message = "Fee name can be at most 100 characters")
        String name,

        @Size(max = 255, message = "Description can be at most 255 characters")
        String description,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be more than 0")
        @Digits(integer = 10, fraction = 2, message = "Amount can have at most 2 decimals")
        BigDecimal amount,

        @NotNull(message = "Frequency is required")
        FeeFrequency frequency,

        // Empty means active
        Boolean active
) {
}
