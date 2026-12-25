package com.hamrosociety.dto.request;

import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.enums.OwnershipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateHouseholdRequest(
        @NotBlank(message = "Household number is required")
        @Size(max = 30, message = "Household number can be at most 30 characters")
        String householdNo,

        @Size(max = 30, message = "House number can be at most 30 characters")
        String houseNumber,

        @NotNull(message = "Ownership type is required")
        OwnershipType ownershipType,

        @NotNull(message = "Status is required")
        HouseholdStatus status,

        // Optional: must be a member of this household
        UUID headMemberId
) {
}
