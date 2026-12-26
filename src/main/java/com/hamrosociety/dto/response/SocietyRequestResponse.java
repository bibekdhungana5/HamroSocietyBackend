package com.hamrosociety.dto.response;

import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.enums.SocietyType;

import java.time.LocalDateTime;
import java.util.UUID;

/** What the applicant sees about their own request. The details fill the form when it is sent again. */
public record SocietyRequestResponse(
        UUID id,
        String name,
        SocietyStatus status,
        String reviewRemarks,
        LocalDateTime requestedAt,
        LocalDateTime reviewedAt,
        SocietyType societyType,
        String registrationNo,
        String province,
        String district,
        String municipality,
        Integer wardNo,
        String address
) {
}
