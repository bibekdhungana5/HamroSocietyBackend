package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.TransactionResponse;
import com.hamrosociety.model.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getFund().getId(),
                transaction.getFund().getName(),
                transaction.getTxnType(),
                transaction.getCategory(),
                transaction.getAmount(),
                transaction.getTxnDate(),
                transaction.getDescription(),
                transaction.getVendorName(),
                transaction.getPayment() == null ? null : transaction.getPayment().getId(),
                transaction.getApprovalStatus(),
                transaction.getRecordedBy().getFullName(),
                transaction.getApprovedBy() == null ? null : transaction.getApprovedBy().getFullName()
        );
    }
}
