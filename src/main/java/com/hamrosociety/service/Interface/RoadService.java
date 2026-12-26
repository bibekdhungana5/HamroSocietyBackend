package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.RoadRequest;
import com.hamrosociety.dto.response.RoadResponse;
import com.hamrosociety.model.MapLocation;

import java.util.List;
import java.util.UUID;

public interface RoadService {

    // Get all roads belonging to the current society
    List<RoadResponse> list();

    // Create a new road
    RoadResponse create(RoadRequest request);

    void remove(UUID roadId);

    // Call this after a place has moved
    void recalculateDistances(MapLocation place);
}