package com.hamrosociety.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProposalRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title can be at most 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(max = 10000, message = "Description can be at most 10000 characters")
        String description,

        @DecimalMin(value = "0", message = "Estimated cost cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Estimated cost can have at most 2 decimals")
        BigDecimal estimatedCost,

        @NotNull(message = "Quorum percent is required")
        @Min(value = 1, message = "Quorum must be 1 to 100")
        @Max(value = 100, message = "Quorum must be 1 to 100")
        Integer quorumPercent,

        @NotNull(message = "Approval percent is required")
        @Min(value = 1, message = "Approval must be 1 to 100")
        @Max(value = 100, message = "Approval must be 1 to 100")
        Integer approvalPercent
) {
}
