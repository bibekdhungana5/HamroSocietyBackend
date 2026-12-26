package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.ExpenseRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.TransactionResponse;
import com.hamrosociety.enums.ApprovalStatus;
import com.hamrosociety.enums.TransactionCategory;
import com.hamrosociety.enums.TransactionType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.TransactionMapper;
import com.hamrosociety.model.Fund;
import com.hamrosociety.model.Payment;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.Transaction;
import com.hamrosociety.repository.FundRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.TransactionRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.TransactionService;
import com.hamrosociety.util.PageUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/** The only class that changes a fund balance. */
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private static final Set<TransactionCategory> INCOME_ONLY =
            EnumSet.of(TransactionCategory.FEE, TransactionCategory.DONATION, TransactionCategory.GRANT);

    private final TransactionRepository transactionRepository;
    private final FundRepository fundRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final TransactionMapper transactionMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> list(UUID fundId, TransactionType type, ApprovalStatus status,
                                                  int page, int size) {
        return PageResponse.of(transactionRepository
                .search(currentUser.societyId(), fundId, type, status, PageUtil.of(page, size))
                .map(transactionMapper::toResponse));
    }

    @Override
    @Transactional
    public TransactionResponse recordExpense(ExpenseRequest request) {
        if (INCOME_ONLY.contains(request.category())) {
            throw ApiException.badRequest("This category is only for income");
        }

        Fund fund = lockActiveFund(request.fundId());
        SocietyMember me = me();
        Transaction expense = newTransaction(fund, TransactionType.EXPENSE, request.category(), request.amount(), me);
        expense.setTxnDate(request.date());
        expense.setDescription(request.description().trim());
        expense.setVendorName(TextUtil.clean(request.vendorName()));

        if (currentUser.isAdmin()) {
            takeFrom(fund, request.amount());
            expense.setApprovalStatus(ApprovalStatus.APPROVED);
            expense.setApprovedBy(me);
        } else {
            expense.setApprovalStatus(ApprovalStatus.PENDING);
        }
        return transactionMapper.toResponse(transactionRepository.save(expense));
    }

    @Override
    @Transactional
    public TransactionResponse approve(UUID transactionId) {
        Transaction expense = lockPending(transactionId);
        takeFrom(lockActiveFund(expense.getFund().getId()), expense.getAmount());
        expense.setApprovalStatus(ApprovalStatus.APPROVED);
        expense.setApprovedBy(me());
        return transactionMapper.toResponse(expense);
    }

    @Override
    @Transactional
    public TransactionResponse reject(UUID transactionId) {
        Transaction expense = lockPending(transactionId);
        expense.setApprovalStatus(ApprovalStatus.REJECTED);
        expense.setApprovedBy(me());
        return transactionMapper.toResponse(expense);
    }

    @Override
    @Transactional
    public void recordPaymentIncome(Payment payment, UUID fundId) {
        Fund fund = lockActiveFund(fundId);
        fund.setBalance(fund.getBalance().add(payment.getAmount()));

        boolean isFee = payment.getInvoice() != null;
        Transaction income = newTransaction(fund, TransactionType.INCOME,
                isFee ? TransactionCategory.FEE : TransactionCategory.OTHER, payment.getAmount(), payment.getReceivedBy());
        income.setTxnDate(payment.getPaidAt().toLocalDate());
        income.setDescription((isFee ? "Fee payment" : payment.getNote()) + " " + payment.getReceiptNo());
        income.setPayment(payment);
        income.setApprovalStatus(ApprovalStatus.APPROVED);
        transactionRepository.save(income);
    }

    /** The lock makes a second request wait, so both cannot spend the same money. */
    private Fund lockActiveFund(UUID fundId) {
        Fund fund = fundRepository.findByIdAndSocietyIdForUpdate(fundId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Fund"));
        if (!fund.isActive()) {
            throw ApiException.conflict("This fund is not active");
        }
        return fund;
    }

    private void takeFrom(Fund fund, BigDecimal amount) {
        BigDecimal left = fund.getBalance().subtract(amount);
        if (left.signum() < 0) {
            throw ApiException.conflict("Not enough money in the fund. Balance: " + fund.getBalance());
        }
        fund.setBalance(left);
    }

    private Transaction lockPending(UUID transactionId) {
        Transaction transaction = transactionRepository
                .findByIdAndSocietyIdForUpdate(transactionId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Transaction"));
        if (transaction.getApprovalStatus() != ApprovalStatus.PENDING) {
            throw ApiException.conflict("This transaction is already " + transaction.getApprovalStatus());
        }
        return transaction;
    }

    private Transaction newTransaction(Fund fund, TransactionType type, TransactionCategory category,
                                       BigDecimal amount, SocietyMember recordedBy) {
        Transaction transaction = new Transaction();
        transaction.setSociety(societyRepository.getReferenceById(currentUser.societyId()));
        transaction.setFund(fund);
        transaction.setTxnType(type);
        transaction.setCategory(category);
        transaction.setAmount(amount);
        transaction.setRecordedBy(recordedBy);
        return transaction;
    }

    private SocietyMember me() {
        return societyMemberRepository.getReferenceById(currentUser.memberId());
    }
}
