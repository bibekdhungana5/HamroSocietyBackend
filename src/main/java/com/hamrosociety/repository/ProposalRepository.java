package com.hamrosociety.repository;

import com.hamrosociety.enums.ProposalStatus;
import com.hamrosociety.model.Proposal;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProposalRepository extends JpaRepository<Proposal, UUID> {

    List<Proposal> findBySocietyId(UUID societyId);

    List<Proposal> findBySocietyIdAndStatus(UUID societyId, ProposalStatus status);

    List<Proposal> findByMeetingId(UUID meetingId);

    Optional<Proposal> findByIdAndSocietyId(UUID id, UUID societyId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Proposal x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<Proposal> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    // For the scheduler, which works for all societies
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Proposal p WHERE p.id = :id")
    Optional<Proposal> findByIdForUpdate(UUID id);

    @Query("""
            SELECT p.id FROM Proposal p
            WHERE p.status = com.hamrosociety.enums.ProposalStatus.VOTING_OPEN AND p.votingEndsAt <= :now
            """)
    List<UUID> findEndedVotingIds(LocalDateTime now);

    @EntityGraph(attributePaths = "proposedBy")
    @Query("""
            SELECT p FROM Proposal p
            WHERE p.society.id = :societyId
              AND (:status IS NULL OR p.status = :status)
              AND (:withDrafts = TRUE OR p.status <> com.hamrosociety.enums.ProposalStatus.DRAFT)
            ORDER BY p.createdAt DESC
            """)
    Page<Proposal> search(UUID societyId, ProposalStatus status, boolean withDrafts, Pageable pageable);
}
