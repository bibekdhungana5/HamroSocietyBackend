package com.hamrosociety.dto.response;

import com.hamrosociety.enums.MemberRole;

import java.util.UUID;

public record SocietyOptionResponse(
        UUID societyId,
        String societyName,
        UUID memberId,
        MemberRole role,
        String committeePosition
) {
}
