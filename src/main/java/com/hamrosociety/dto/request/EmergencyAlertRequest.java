package com.hamrosociety.dto.request;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.enums.AlertSeverity;
import com.hamrosociety.enums.AlertType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EmergencyAlertRequest(
        @NotNull(message = "Alert type is required")
        AlertType alertType,

        @NotNull(message = "Severity is required")
        AlertSeverity severity,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title can be at most 200 characters")
        String title,

        @NotBlank(message = "Message is required")
        @Size(max = 1000, message = "Message can be at most 1000 characters")
        String message,

        // Optional
        @Valid
        LocationPin location
) {
}
