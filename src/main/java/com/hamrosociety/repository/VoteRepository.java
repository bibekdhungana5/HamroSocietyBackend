package com.hamrosociety.repository;

import com.hamrosociety.enums.VoteChoice;
import com.hamrosociety.model.Vote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VoteRepository extends JpaRepository<Vote, UUID> {

    List<Vote> findByProposalId(UUID proposalId);

    Optional<Vote> findByProposalIdAndMemberId(UUID proposalId, UUID memberId);

    boolean existsByProposalIdAndMemberId(UUID proposalId, UUID memberId);

    long countByProposalIdAndChoice(UUID proposalId, VoteChoice choice);
}
