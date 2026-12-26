package com.hamrosociety.dto.request;

import com.hamrosociety.dto.MapPoint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record RoadRequest(

        @NotNull
        UUID fromLocationId,

        @NotNull
        UUID toLocationId,

        @Size(max = 150)
        String name,

        boolean bidirectional,

        // Bend points in order from "from" to "to". Leave out for a straight road
        @Size(max = 200, message = "A road can have at most 200 bend points")
        List<@NotNull(message = "A bend point cannot be empty") @Valid MapPoint> pathPoints

) {}