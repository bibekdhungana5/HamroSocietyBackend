package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.response.RouteResponse;

import java.util.UUID;

public interface RouteService {

    // Shortest way between two places of the current society
    RouteResponse find(UUID fromId, UUID toId);
}
