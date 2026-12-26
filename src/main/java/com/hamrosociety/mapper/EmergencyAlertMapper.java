package com.hamrosociety.mapper;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.dto.response.EmergencyAlertResponse;
import com.hamrosociety.model.EmergencyAlert;
import org.springframework.stereotype.Component;

@Component
public class EmergencyAlertMapper {

    public EmergencyAlertResponse toResponse(EmergencyAlert alert) {
        return new EmergencyAlertResponse(alert.getId(), alert.getAlertType(), alert.getSeverity(), alert.getTitle(),
                alert.getMessage(), alert.getStatus(), alert.getSentBy().getFullName(), alert.getSentAt(),
                LocationPin.of(alert.getPin()));
    }
}
