package com.hamrosociety.dto.response;

import com.hamrosociety.enums.ApprovalStatus;
import com.hamrosociety.enums.TransactionCategory;
import com.hamrosociety.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        UUID fundId,
        String fundName,
        TransactionType type,
        TransactionCategory category,
        BigDecimal amount,
        LocalDate date,
        String description,
        String vendorName,
        UUID paymentId,
        ApprovalStatus approvalStatus,
        String recordedBy,
        String approvedBy
) {
}
