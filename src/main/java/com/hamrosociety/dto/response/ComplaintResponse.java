package com.hamrosociety.dto.response;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.enums.ComplaintCategory;
import com.hamrosociety.enums.ComplaintPriority;
import com.hamrosociety.enums.ComplaintStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record ComplaintResponse(
        UUID id,
        ComplaintCategory category,
        String title,
        String description,
        ComplaintPriority priority,
        ComplaintStatus status,
        String submittedBy,
        String assignedTo,
        String resolutionNote,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt,
        LocationPin location
) {
}
