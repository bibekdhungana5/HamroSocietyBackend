package com.hamrosociety.dto.response;

import com.hamrosociety.enums.NoticeCategory;
import com.hamrosociety.enums.NoticeStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record NoticeResponse(
        UUID id,
        String title,
        String body,
        NoticeCategory category,
        boolean pinned,
        NoticeStatus status,
        String publishedBy,
        LocalDateTime publishedAt,
        LocalDateTime expiresAt
) {
}
