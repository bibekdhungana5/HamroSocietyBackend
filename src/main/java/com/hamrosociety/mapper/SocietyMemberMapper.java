package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.SocietyOptionResponse;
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
}
