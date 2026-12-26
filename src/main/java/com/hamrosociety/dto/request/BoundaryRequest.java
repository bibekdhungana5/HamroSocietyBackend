package com.hamrosociety.dto.request;

import com.hamrosociety.dto.MapPoint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BoundaryRequest(

        // The corners in order. The last one is joined to the first one
        @NotNull(message = "Corners are required")
        @Size(min = 3, max = 200, message = "A boundary needs 3 to 200 corners")
        List<@NotNull(message = "A corner cannot be empty") @Valid MapPoint> points

) {}
