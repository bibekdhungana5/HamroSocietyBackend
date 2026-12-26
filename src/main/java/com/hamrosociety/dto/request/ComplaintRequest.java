package com.hamrosociety.dto.request;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.enums.ComplaintCategory;
import com.hamrosociety.enums.ComplaintPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComplaintRequest(
        @NotNull(message = "Category is required")
        ComplaintCategory category,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title can be at most 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(max = 5000, message = "Description can be at most 5000 characters")
        String description,

        // Empty means MEDIUM
        ComplaintPriority priority,

        // Optional
        @Valid
        LocationPin location
) {
}
