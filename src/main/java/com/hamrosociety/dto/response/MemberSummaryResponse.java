package com.hamrosociety.dto.response;

import com.hamrosociety.enums.MemberRole;

import java.util.UUID;

/** The only member details a resident can see about others. */
public record MemberSummaryResponse(
        UUID id,
        String fullName,
        MemberRole role,
        String committeePosition,
        String householdNo
) {
}
