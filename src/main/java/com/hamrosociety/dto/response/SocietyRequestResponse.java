package com.hamrosociety.dto.response;

import com.hamrosociety.enums.SocietyStatus;

import java.time.LocalDateTime;
import java.util.UUID;

/** What the applicant sees about their own request. */
public record SocietyRequestResponse(
        UUID id,
        String name,
        SocietyStatus status,
        String reviewRemarks,
        LocalDateTime requestedAt,
        LocalDateTime reviewedAt
) {
}
