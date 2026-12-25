package com.hamrosociety.dto.response;

import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.enums.SocietyType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** What the DEVELOPER sees when reviewing. */
public record SocietyReviewResponse(
        UUID id,
        String name,
        SocietyType societyType,
        String registrationNo,
        String province,
        String district,
        String municipality,
        Integer wardNo,
        String address,
        String contactPhone,
        String contactEmail,
        LocalDate establishedOn,
        SocietyStatus status,
        UserResponse applicant,
        String reviewRemarks,
        LocalDateTime requestedAt,
        LocalDateTime reviewedAt
) {
}
