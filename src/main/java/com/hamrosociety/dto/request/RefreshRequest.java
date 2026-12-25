package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record RefreshRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken,

        // Optional: the society that was selected before the refresh
        UUID societyId
) {
}
