package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.HouseholdResponse;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.SocietyMember;
import org.springframework.stereotype.Component;

@Component
public class HouseholdMapper {

    public HouseholdResponse toResponse(Household household) {
        SocietyMember head = household.getHeadMember();
        return new HouseholdResponse(
                household.getId(),
                household.getHouseholdNo(),
                household.getHouseNumber(),
                household.getOwnershipType(),
                household.getStatus(),
                head == null ? null : head.getId(),
                head == null ? null : head.getFullName()
        );
    }
}
