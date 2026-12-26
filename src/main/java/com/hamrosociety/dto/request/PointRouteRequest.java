package com.hamrosociety.dto.request;

import com.hamrosociety.dto.MapPoint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PointRouteRequest(
        @NotNull @Valid MapPoint from,
        @NotNull @Valid MapPoint to
) {}
