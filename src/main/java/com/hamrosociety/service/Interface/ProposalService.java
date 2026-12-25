package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.OpenVotingRequest;
import com.hamrosociety.dto.request.ProposalRequest;
import com.hamrosociety.dto.request.VoteRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.ProposalDetailResponse;
import com.hamrosociety.dto.response.ProposalResponse;
import com.hamrosociety.enums.ProposalStatus;

import java.util.List;
import java.util.UUID;

public interface ProposalService {

    /** Residents do not see drafts. */
    PageResponse<ProposalResponse> list(ProposalStatus status, int page, int size);

    ProposalDetailResponse get(UUID proposalId);

    ProposalResponse create(ProposalRequest request);

    /** Only a DRAFT can be edited. */
    ProposalResponse update(UUID proposalId, ProposalRequest request);

    ProposalResponse openVoting(UUID proposalId, OpenVotingRequest request);

    void vote(UUID proposalId, VoteRequest request);

    /** Used by VotingScheduler. */
    List<UUID> findEndedVotings();

    void decideResult(UUID proposalId);
}
