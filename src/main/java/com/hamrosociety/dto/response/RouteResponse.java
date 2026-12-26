package com.hamrosociety.dto.response;

import com.hamrosociety.dto.MapPoint;

import java.math.BigDecimal;
import java.util.List;

/** Places and polyline are in walking order. The polyline also has the bend points of the roads. */
public record RouteResponse(
        List<LocationResponse> places,
        BigDecimal totalDistanceM,
        List<MapPoint> polyline
) {}
