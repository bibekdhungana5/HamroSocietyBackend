package com.hamrosociety.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record OpenVotingRequest(
        // Empty means now
        LocalDateTime startsAt,

        @NotNull(message = "End time is required")
        @Future(message = "End time must be in the future")
        LocalDateTime endsAt
) {
}
