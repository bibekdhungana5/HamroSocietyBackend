package com.hamrosociety.repository;

import com.hamrosociety.model.Household;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdRepository extends JpaRepository<Household, UUID> {

    List<Household> findBySocietyId(UUID societyId);

    Optional<Household> findBySocietyIdAndHouseholdNo(UUID societyId, String householdNo);

    boolean existsBySocietyIdAndHouseholdNo(UUID societyId, String householdNo);
}
