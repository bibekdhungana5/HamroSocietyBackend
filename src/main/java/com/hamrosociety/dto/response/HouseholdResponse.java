package com.hamrosociety.dto.response;

import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.enums.OwnershipType;

import java.util.UUID;

public record HouseholdResponse(
        UUID id,
        String householdNo,
        String houseNumber,
        OwnershipType ownershipType,
        HouseholdStatus status,
        UUID headMemberId,
        String headMemberName
) {
}
