package com.hamrosociety.repository;

import com.hamrosociety.enums.ComplaintStatus;
import com.hamrosociety.model.Complaint;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {

    List<Complaint> findBySocietyId(UUID societyId);

    List<Complaint> findBySocietyIdAndStatus(UUID societyId, ComplaintStatus status);

    List<Complaint> findBySubmittedById(UUID memberId);

    List<Complaint> findByAssignedToId(UUID memberId);

    Optional<Complaint> findByIdAndSocietyId(UUID id, UUID societyId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Complaint x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<Complaint> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    @EntityGraph(attributePaths = {"submittedBy", "assignedTo"})
    @Query("""
            SELECT c FROM Complaint c
            WHERE c.society.id = :societyId
              AND (:status IS NULL OR c.status = :status)
              AND (:submittedBy IS NULL OR c.submittedBy.id = :submittedBy)
            ORDER BY c.createdAt DESC
            """)
    Page<Complaint> search(UUID societyId, ComplaintStatus status, UUID submittedBy, Pageable pageable);
}
