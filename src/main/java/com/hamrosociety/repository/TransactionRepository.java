package com.hamrosociety.repository;

import com.hamrosociety.dto.response.FundSummaryResponse.CategoryTotal;
import com.hamrosociety.enums.ApprovalStatus;
import com.hamrosociety.enums.TransactionType;
import com.hamrosociety.model.Transaction;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    List<Transaction> findBySocietyId(UUID societyId);

    List<Transaction> findByFundId(UUID fundId);

    List<Transaction> findBySocietyIdAndTxnDateBetween(UUID societyId, LocalDate from, LocalDate to);

    List<Transaction> findBySocietyIdAndApprovalStatus(UUID societyId, ApprovalStatus status);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Transaction x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<Transaction> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    @EntityGraph(attributePaths = {"fund", "recordedBy", "approvedBy"})
    @Query("""
            SELECT t FROM Transaction t
            WHERE t.society.id = :societyId
              AND (:fundId IS NULL OR t.fund.id = :fundId)
              AND (:type IS NULL OR t.txnType = :type)
              AND (:status IS NULL OR t.approvalStatus = :status)
            ORDER BY t.txnDate DESC, t.createdAt DESC
            """)
    Page<Transaction> search(UUID societyId, UUID fundId, TransactionType type, ApprovalStatus status, Pageable pageable);

    // Approved income and expense per category
    @Query("""
            SELECT new com.hamrosociety.dto.response.FundSummaryResponse$CategoryTotal(t.txnType, t.category, SUM(t.amount))
            FROM Transaction t
            WHERE t.society.id = :societyId
              AND t.approvalStatus = com.hamrosociety.enums.ApprovalStatus.APPROVED
              AND (:from IS NULL OR t.txnDate >= :from)
              AND (:to IS NULL OR t.txnDate <= :to)
            GROUP BY t.txnType, t.category
            ORDER BY t.txnType, t.category
            """)
    List<CategoryTotal> sumByCategory(UUID societyId, LocalDate from, LocalDate to);
}
