package com.hamrosociety.dto.response;

import com.hamrosociety.dto.MapPoint;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RoadResponse(
        UUID id,
        String name,
        UUID fromLocationId,
        UUID toLocationId,
        BigDecimal distanceM,
        boolean bidirectional,
        List<MapPoint> pathPoints
) {}