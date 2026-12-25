package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.ExpenseRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.TransactionResponse;
import com.hamrosociety.enums.ApprovalStatus;
import com.hamrosociety.enums.TransactionType;
import com.hamrosociety.model.Payment;

import java.util.UUID;

public interface TransactionService {

    PageResponse<TransactionResponse> list(UUID fundId, TransactionType type, ApprovalStatus status, int page, int size);

    /** By ADMIN: APPROVED directly. By COMMITTEE: PENDING. */
    TransactionResponse recordExpense(ExpenseRequest request);

    TransactionResponse approve(UUID transactionId);

    TransactionResponse reject(UUID transactionId);

    /** Puts a fee payment into the fund. Called by PaymentService inside its own transaction. */
    void recordPaymentIncome(Payment payment, UUID fundId);
}
