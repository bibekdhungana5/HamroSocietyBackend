package com.hamrosociety.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record FundResponse(UUID id, String name, String description, BigDecimal balance, boolean active) {
}
