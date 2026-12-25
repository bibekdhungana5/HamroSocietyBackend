package com.hamrosociety.dto.response;

import com.hamrosociety.enums.PlatformRole;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String phone,
        String email,
        PlatformRole platformRole
) {
}
