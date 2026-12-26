package com.hamrosociety.dto;

import com.hamrosociety.model.MapPin;
import com.hamrosociety.util.TextUtil;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Where a complaint or an emergency is. The name is only there when a known place was chosen. */
public record LocationPin(
        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90", message = "Latitude is not valid")
        @DecimalMax(value = "90", message = "Latitude is not valid")
        BigDecimal lat,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180", message = "Longitude is not valid")
        @DecimalMax(value = "180", message = "Longitude is not valid")
        BigDecimal lng,

        @Size(max = 150, message = "Location name can be at most 150 characters")
        String name
) {

    public static LocationPin of(MapPin pin) {
        return pin == null || pin.getLatitude() == null ? null
                : new LocationPin(pin.getLatitude(), pin.getLongitude(), pin.getLocationName());
    }

    public static MapPin toPin(LocationPin location) {
        return location == null ? null : new MapPin(location.lat(), location.lng(), TextUtil.clean(location.name()));
    }
}
