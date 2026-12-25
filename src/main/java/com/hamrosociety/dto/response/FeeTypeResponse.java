package com.hamrosociety.dto.response;

import com.hamrosociety.enums.FeeFrequency;

import java.math.BigDecimal;
import java.util.UUID;

public record FeeTypeResponse(
        UUID id,
        String name,
        String description,
        BigDecimal amount,
        FeeFrequency frequency,
        boolean active
) {
}
