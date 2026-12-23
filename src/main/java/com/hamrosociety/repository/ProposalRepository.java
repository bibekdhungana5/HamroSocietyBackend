package com.hamrosociety.repository;

import com.hamrosociety.enums.ProposalStatus;
import com.hamrosociety.model.Proposal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProposalRepository extends JpaRepository<Proposal, UUID> {

    List<Proposal> findBySocietyId(UUID societyId);

    List<Proposal> findBySocietyIdAndStatus(UUID societyId, ProposalStatus status);

    List<Proposal> findByMeetingId(UUID meetingId);
}
