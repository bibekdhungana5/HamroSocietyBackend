package com.hamrosociety.dto.response;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.enums.AlertSeverity;
import com.hamrosociety.enums.AlertStatus;
import com.hamrosociety.enums.AlertType;

import java.time.LocalDateTime;
import java.util.UUID;

public record EmergencyAlertResponse(
        UUID id,
        AlertType alertType,
        AlertSeverity severity,
        String title,
        String message,
        AlertStatus status,
        String sentBy,
        LocalDateTime sentAt,
        LocationPin location
) {
}
