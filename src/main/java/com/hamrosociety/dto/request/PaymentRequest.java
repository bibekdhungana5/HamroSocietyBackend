package com.hamrosociety.dto.request;

import com.hamrosociety.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRequest(
        @NotNull(message = "Invoice is required")
        UUID invoiceId,

        @NotNull(message = "Fund is required")
        UUID fundId,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be more than 0")
        @Digits(integer = 10, fraction = 2, message = "Amount can have at most 2 decimals")
        BigDecimal amount,

        @NotNull(message = "Payment method is required")
        PaymentMethod method,

        // eSewa, Khalti, bank or cheque number
        @Size(max = 100, message = "Reference can be at most 100 characters")
        String transactionRef
) {
}
