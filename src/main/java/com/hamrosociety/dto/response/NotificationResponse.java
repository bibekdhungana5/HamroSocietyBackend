package com.hamrosociety.dto.response;

import com.hamrosociety.enums.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String body,
        String refType,
        UUID refId,
        boolean read,
        LocalDateTime createdAt
) {
}
