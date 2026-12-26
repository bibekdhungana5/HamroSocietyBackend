
package com.hamrosociety.dto.response;

import com.hamrosociety.enums.LocationType;
import java.math.BigDecimal;
import java.util.UUID;

public record LocationResponse(
        UUID id,
        String name,
        LocationType locationType,
        BigDecimal latitude,
        BigDecimal longitude,
        String description
) {}
