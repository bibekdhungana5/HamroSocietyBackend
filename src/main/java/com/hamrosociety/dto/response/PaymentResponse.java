package com.hamrosociety.dto.response;

import com.hamrosociety.enums.PaymentMethod;
import com.hamrosociety.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        String receiptNo,
        UUID invoiceId,
        UUID householdId,
        String householdNo,
        String feeName,
        BigDecimal amount,
        PaymentMethod method,
        String transactionRef,
        PaymentStatus status,
        LocalDateTime paidAt,
        String receivedBy,
        UUID paidById,
        String paidBy,
        String note
) {
}
