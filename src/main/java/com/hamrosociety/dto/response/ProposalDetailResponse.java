package com.hamrosociety.dto.response;

import com.hamrosociety.enums.VoteChoice;

/** counts is null until voting has ended, so early votes do not influence others. */
public record ProposalDetailResponse(ProposalResponse proposal, VoteChoice myVote, VoteCountsResponse counts) {
}
