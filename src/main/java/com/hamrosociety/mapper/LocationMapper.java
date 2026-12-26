
package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.LocationResponse;
import com.hamrosociety.model.MapLocation;
import org.springframework.stereotype.Component;

@Component
public class LocationMapper {

    public LocationResponse toResponse(MapLocation l) {

        return new LocationResponse(
                l.getId(),
                l.getName(),
                l.getLocationType(),
                l.getLatitude(),
                l.getLongitude(),
                l.getDescription()
        );
    }
}
