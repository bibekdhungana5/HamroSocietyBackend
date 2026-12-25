package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SelectSocietyRequest(
        @NotNull(message = "Society is required")
        UUID societyId
) {
}
