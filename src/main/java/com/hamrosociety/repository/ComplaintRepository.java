package com.hamrosociety.repository;

import com.hamrosociety.enums.ComplaintStatus;
import com.hamrosociety.model.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {

    List<Complaint> findBySocietyId(UUID societyId);

    List<Complaint> findBySocietyIdAndStatus(UUID societyId, ComplaintStatus status);

    List<Complaint> findBySubmittedById(UUID memberId);

    List<Complaint> findByAssignedToId(UUID memberId);
}
