package com.hamrosociety.repository;

import com.hamrosociety.model.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findBySocietyId(UUID societyId);

    List<Payment> findByHouseholdId(UUID householdId);

    Optional<Payment> findBySocietyIdAndReceiptNo(UUID societyId, String receiptNo);

    boolean existsBySocietyIdAndReceiptNo(UUID societyId, String receiptNo);

    @EntityGraph(attributePaths = {"household", "invoice.feeType", "receivedBy", "paidBy"})
    @Query("""
            SELECT p FROM Payment p
            WHERE p.society.id = :societyId
              AND (:householdId IS NULL OR p.household.id = :householdId)
            ORDER BY p.paidAt DESC
            """)
    Page<Payment> search(UUID societyId, UUID householdId, Pageable pageable);
}
