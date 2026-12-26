package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.MapPoint;
import com.hamrosociety.dto.response.RouteResponse;

import java.util.UUID;

public interface RouteService {

    // Shortest way between two places of the current society
    RouteResponse find(UUID fromId, UUID toId);

    // Shortest way from any point, for example where the phone is now
    RouteResponse findFromPoint(MapPoint from, UUID toId);

    // Shortest way between any two points, for example from the phone to an emergency
    RouteResponse findBetweenPoints(MapPoint from, MapPoint to);
}
