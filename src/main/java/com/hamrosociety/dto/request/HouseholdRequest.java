package com.hamrosociety.dto.request;

import com.hamrosociety.enums.OwnershipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HouseholdRequest(
        @NotBlank(message = "Household number is required")
        @Size(max = 30, message = "Household number can be at most 30 characters")
        String householdNo,

        @Size(max = 30, message = "House number can be at most 30 characters")
        String houseNumber,

        @NotNull(message = "Ownership type is required")
        OwnershipType ownershipType
) {
}
