
package com.hamrosociety.dto.request;

import com.hamrosociety.enums.LocationType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record LocationRequest(
        @NotBlank
        @Size(max = 150)
        String name,

        @NotNull
        LocationType locationType,

        @NotNull
        @DecimalMin("-90")
        @DecimalMax("90")
        BigDecimal latitude,

        @NotNull
        @DecimalMin("-180")
        @DecimalMax("180")
        BigDecimal longitude,

        @Size(max = 255)
        String description
) {}
