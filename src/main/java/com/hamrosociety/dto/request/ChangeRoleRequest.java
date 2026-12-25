package com.hamrosociety.dto.request;

import com.hamrosociety.enums.MemberRole;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeRoleRequest(
        @NotNull(message = "Role is required")
        MemberRole role,

        @Size(max = 60, message = "Committee position can be at most 60 characters")
        String committeePosition
) {
}
