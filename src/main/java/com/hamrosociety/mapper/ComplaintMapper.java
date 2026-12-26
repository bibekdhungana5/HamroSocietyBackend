package com.hamrosociety.mapper;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.dto.response.ComplaintResponse;
import com.hamrosociety.model.Complaint;
import org.springframework.stereotype.Component;

@Component
public class ComplaintMapper {

    public ComplaintResponse toResponse(Complaint complaint) {
        return new ComplaintResponse(
                complaint.getId(),
                complaint.getCategory(),
                complaint.getTitle(),
                complaint.getDescription(),
                complaint.getPriority(),
                complaint.getStatus(),
                complaint.getSubmittedBy().getFullName(),
                complaint.getAssignedTo() == null ? null : complaint.getAssignedTo().getFullName(),
                complaint.getResolutionNote(),
                complaint.getCreatedAt(),
                complaint.getResolvedAt(),
                LocationPin.of(complaint.getPin())
        );
    }
}
