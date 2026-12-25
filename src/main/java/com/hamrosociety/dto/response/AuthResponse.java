package com.hamrosociety.dto.response;

import java.util.List;
import java.util.UUID;

/** selectedSocietyId is null when the user has many societies and must choose one. */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserResponse user,
        UUID selectedSocietyId,
        List<SocietyOptionResponse> societies
) {
}
