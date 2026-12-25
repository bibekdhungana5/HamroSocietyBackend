package com.hamrosociety.dto.response;

import com.hamrosociety.enums.ProposalStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ProposalResponse(
        UUID id,
        String title,
        String description,
        BigDecimal estimatedCost,
        ProposalStatus status,
        LocalDateTime votingStartsAt,
        LocalDateTime votingEndsAt,
        Integer quorumPercent,
        Integer approvalPercent,
        String proposedBy
) {
}
