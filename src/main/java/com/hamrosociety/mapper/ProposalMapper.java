package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.ProposalResponse;
import com.hamrosociety.model.Proposal;
import org.springframework.stereotype.Component;

@Component
public class ProposalMapper {

    public ProposalResponse toResponse(Proposal proposal) {
        return new ProposalResponse(
                proposal.getId(),
                proposal.getTitle(),
                proposal.getDescription(),
                proposal.getEstimatedCost(),
                proposal.getStatus(),
                proposal.getVotingStartsAt(),
                proposal.getVotingEndsAt(),
                proposal.getQuorumPercent(),
                proposal.getApprovalPercent(),
                proposal.getProposedBy().getFullName()
        );
    }
}
