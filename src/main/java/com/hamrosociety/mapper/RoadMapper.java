package com.hamrosociety.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.response.RoadResponse;
import com.hamrosociety.model.MapRoad;
import com.hamrosociety.util.GeoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RoadMapper {

    private final ObjectMapper objectMapper;

    public RoadResponse toResponse(MapRoad road) {

        return new RoadResponse(
                road.getId(),
                road.getName(),
                road.getFromLocation().getId(),
                road.getToLocation().getId(),
                road.getDistanceM(),
                road.isBidirectional(),
                toPoints(road.getPathPoints())
        );
    }

    /** The whole road as one line: from, each bend point, to. */
    public List<MapPoint> toLine(MapRoad road) {

        List<MapPoint> line = new ArrayList<>();
        line.add(MapPoint.of(road.getFromLocation()));
        line.addAll(toPoints(road.getPathPoints()));
        line.add(MapPoint.of(road.getToLocation()));
        return line;
    }

    /** Bend points -> the JSON text saved in the database. */
    public String toJson(List<MapPoint> points) {

        List<MapPoint> rounded = points == null ? List.of() : points.stream()
                .map(p -> new MapPoint(GeoUtil.roundCoordinate(p.lat()), GeoUtil.roundCoordinate(p.lng())))
                .toList();
        try {
            return objectMapper.writeValueAsString(rounded);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not save the bend points", e);
        }
    }

    /** The saved JSON text -> bend points. Roads saved before this column existed have none. */
    public List<MapPoint> toPoints(String json) {

        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return List.of(objectMapper.readValue(json, MapPoint[].class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The saved bend points are not valid JSON", e);
        }
    }
}
