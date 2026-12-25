package com.hamrosociety.dto.response;

import com.hamrosociety.enums.TransactionCategory;
import com.hamrosociety.enums.TransactionType;

import java.math.BigDecimal;
import java.util.List;

/** Only APPROVED transactions are counted. */
public record FundSummaryResponse(
        BigDecimal totalBalance,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        List<CategoryTotal> categories
) {
    public record CategoryTotal(TransactionType type, TransactionCategory category, BigDecimal total) {
    }
}
