package com.hamrosociety.dto;

import com.hamrosociety.model.MapLocation;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** One coordinate. Used in requests, in responses and in the saved JSON of a road. */
public record MapPoint(
        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90", message = "Latitude must be between -90 and 90")
        Double lat,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180", message = "Longitude must be between -180 and 180")
        Double lng
) {
    public static MapPoint of(MapLocation place) {
        return new MapPoint(place.getLatitude().doubleValue(), place.getLongitude().doubleValue());
    }
}
