package com.hamrosociety.repository;

import com.hamrosociety.enums.ApprovalStatus;
import com.hamrosociety.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    List<Transaction> findBySocietyId(UUID societyId);

    List<Transaction> findByFundId(UUID fundId);

    List<Transaction> findBySocietyIdAndTxnDateBetween(UUID societyId, LocalDate from, LocalDate to);

    List<Transaction> findBySocietyIdAndApprovalStatus(UUID societyId, ApprovalStatus status);
}
