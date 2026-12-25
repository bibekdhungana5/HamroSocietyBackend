package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.SocietyRequestResponse;
import com.hamrosociety.dto.response.SocietyReviewResponse;
import com.hamrosociety.model.Society;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SocietyMapper {

    private final UserMapper userMapper;

    public SocietyRequestResponse toRequest(Society society) {
        return new SocietyRequestResponse(society.getId(), society.getName(), society.getStatus(),
                society.getReviewRemarks(), society.getCreatedAt(), society.getReviewedAt());
    }

    /** The PDF file name is not returned. The PDF has its own endpoint. */
    public SocietyReviewResponse toReview(Society society) {
        return new SocietyReviewResponse(
                society.getId(),
                society.getName(),
                society.getSocietyType(),
                society.getRegistrationNo(),
                society.getProvince(),
                society.getDistrict(),
                society.getMunicipality(),
                society.getWardNo(),
                society.getAddress(),
                society.getContactPhone(),
                society.getContactEmail(),
                society.getEstablishedOn(),
                society.getStatus(),
                userMapper.toResponse(society.getRequestedBy()),
                society.getReviewRemarks(),
                society.getCreatedAt(),
                society.getReviewedAt()
        );
    }
}
