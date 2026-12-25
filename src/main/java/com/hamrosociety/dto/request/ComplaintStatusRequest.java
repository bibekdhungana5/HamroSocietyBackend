package com.hamrosociety.dto.request;

import com.hamrosociety.enums.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComplaintStatusRequest(
        @NotNull(message = "Status is required")
        ComplaintStatus status,

        // Required for RESOLVED and REJECTED
        @Size(max = 1000, message = "Resolution note can be at most 1000 characters")
        String resolutionNote
) {
}
