package com.hamrosociety.dto.response;

import com.hamrosociety.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        UUID householdId,
        String householdNo,
        String feeName,
        LocalDate periodStart,
        LocalDate periodEnd,
        BigDecimal amountDue,
        BigDecimal amountPaid,
        BigDecimal amountLeft,
        LocalDate dueDate,
        InvoiceStatus status
) {
}
