package com.hamrosociety.dto.response;

import java.util.List;
import java.util.UUID;

public record MeResponse(
        UserResponse user,
        UUID selectedSocietyId,
        List<SocietyOptionResponse> societies
) {
}
