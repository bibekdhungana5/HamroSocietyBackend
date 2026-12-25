package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.MemberResponse;
import com.hamrosociety.dto.response.MemberSummaryResponse;
import com.hamrosociety.dto.response.SocietyOptionResponse;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.SocietyMember;
import org.springframework.stereotype.Component;

@Component
public class SocietyMemberMapper {

    public SocietyOptionResponse toOption(SocietyMember member) {
        return new SocietyOptionResponse(
                member.getSociety().getId(),
                member.getSociety().getName(),
                member.getId(),
                member.getRole(),
                member.getCommitteePosition()
        );
    }

    public MemberResponse toResponse(SocietyMember member) {
        Household household = member.getHousehold();
        return new MemberResponse(
                member.getId(),
                member.getFullName(),
                member.getPhone(),
                member.getEmail(),
                household == null ? null : household.getId(),
                household == null ? null : household.getHouseholdNo(),
                member.getGender(),
                member.getDateOfBirth(),
                member.getCitizenshipNo(),
                member.getRelationToHead(),
                member.getRole(),
                member.getCommitteePosition(),
                member.getRegistrationStatus(),
                member.getJoinedOn()
        );
    }

    public MemberSummaryResponse toSummary(SocietyMember member) {
        return new MemberSummaryResponse(
                member.getId(),
                member.getFullName(),
                member.getRole(),
                member.getCommitteePosition(),
                member.getHousehold() == null ? null : member.getHousehold().getHouseholdNo()
        );
    }
}
