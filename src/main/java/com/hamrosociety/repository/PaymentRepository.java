package com.hamrosociety.repository;

import com.hamrosociety.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findBySocietyId(UUID societyId);

    List<Payment> findByHouseholdId(UUID householdId);

    Optional<Payment> findBySocietyIdAndReceiptNo(UUID societyId, String receiptNo);

    boolean existsBySocietyIdAndReceiptNo(UUID societyId, String receiptNo);
}
