package com.hamrosociety.repository;

import com.hamrosociety.enums.InvoiceStatus;
import com.hamrosociety.model.FeeInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeInvoiceRepository extends JpaRepository<FeeInvoice, UUID> {

    List<FeeInvoice> findBySocietyId(UUID societyId);

    List<FeeInvoice> findByHouseholdId(UUID householdId);

    List<FeeInvoice> findBySocietyIdAndStatus(UUID societyId, InvoiceStatus status);

    Optional<FeeInvoice> findByHouseholdIdAndFeeTypeIdAndPeriodStart(UUID householdId, UUID feeTypeId, LocalDate periodStart);
}
