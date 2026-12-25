package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record CreateInvoicesRequest(
        @NotNull(message = "Fee type is required")
        UUID feeTypeId,

        @NotNull(message = "Period start is required")
        LocalDate periodStart,

        @NotNull(message = "Due date is required")
        LocalDate dueDate
) {
}
