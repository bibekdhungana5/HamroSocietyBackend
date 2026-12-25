package com.hamrosociety.dto.response;

import com.hamrosociety.enums.Gender;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;

import java.time.LocalDate;
import java.util.UUID;

/** Full details, only for ADMIN and COMMITTEE. */
public record MemberResponse(
        UUID id,
        String fullName,
        String phone,
        String email,
        UUID householdId,
        String householdNo,
        Gender gender,
        LocalDate dateOfBirth,
        String citizenshipNo,
        String relationToHead,
        MemberRole role,
        String committeePosition,
        RegistrationStatus registrationStatus,
        LocalDate joinedOn
) {
    // Spring prints responses in debug logs, so private data is left out
    @Override
    public String toString() {
        return "MemberResponse[id=" + id + "]";
    }
}
