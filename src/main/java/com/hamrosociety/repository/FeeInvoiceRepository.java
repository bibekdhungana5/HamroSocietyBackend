package com.hamrosociety.repository;

import com.hamrosociety.enums.InvoiceStatus;
import com.hamrosociety.model.FeeInvoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface FeeInvoiceRepository extends JpaRepository<FeeInvoice, UUID> {

    List<FeeInvoice> findBySocietyId(UUID societyId);

    List<FeeInvoice> findByHouseholdId(UUID householdId);

    List<FeeInvoice> findBySocietyIdAndStatus(UUID societyId, InvoiceStatus status);

    Optional<FeeInvoice> findByHouseholdIdAndFeeTypeIdAndPeriodStart(UUID householdId, UUID feeTypeId, LocalDate periodStart);

    Optional<FeeInvoice> findByIdAndSocietyId(UUID id, UUID societyId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM FeeInvoice x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<FeeInvoice> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    @EntityGraph(attributePaths = {"household", "feeType"})
    @Query("""
            SELECT i FROM FeeInvoice i
            WHERE i.society.id = :societyId
              AND (:status IS NULL OR i.status = :status)
              AND (:householdId IS NULL OR i.household.id = :householdId)
              AND (:feeTypeId IS NULL OR i.feeType.id = :feeTypeId)
            ORDER BY i.dueDate DESC, i.id
            """)
    Page<FeeInvoice> search(UUID societyId, InvoiceStatus status, UUID householdId, UUID feeTypeId, Pageable pageable);

    // Households that already have this fee for any part of the period
    @Query("""
            SELECT i.household.id FROM FeeInvoice i
            WHERE i.feeType.id = :feeTypeId AND i.periodStart <= :end AND i.periodEnd >= :start
            """)
    Set<UUID> findInvoicedHouseholdIds(UUID feeTypeId, LocalDate start, LocalDate end);

    // For ONE_TIME fees: households that ever got this fee
    @Query("SELECT i.household.id FROM FeeInvoice i WHERE i.feeType.id = :feeTypeId")
    Set<UUID> findInvoicedHouseholdIds(UUID feeTypeId);

    @Modifying
    @Query("""
            UPDATE FeeInvoice i SET i.status = com.hamrosociety.enums.InvoiceStatus.OVERDUE
            WHERE i.dueDate < :today
              AND i.status IN (com.hamrosociety.enums.InvoiceStatus.UNPAID, com.hamrosociety.enums.InvoiceStatus.PARTIAL)
            """)
    int markOverdue(LocalDate today);
}
