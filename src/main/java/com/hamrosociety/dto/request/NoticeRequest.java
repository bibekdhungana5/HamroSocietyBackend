package com.hamrosociety.dto.request;

import com.hamrosociety.enums.NoticeCategory;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record NoticeRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title can be at most 200 characters")
        String title,

        @NotBlank(message = "Text is required")
        @Size(max = 10000, message = "Text can be at most 10000 characters")
        String body,

        @NotNull(message = "Category is required")
        NoticeCategory category,

        // Empty means it never expires
        @Future(message = "Expiry must be in the future")
        LocalDateTime expiresAt
) {
}
