package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignComplaintRequest(@NotNull(message = "Member is required") UUID memberId) {
}
