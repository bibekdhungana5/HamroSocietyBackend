package com.hamrosociety.repository;

import com.hamrosociety.model.FeeType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FeeTypeRepository extends JpaRepository<FeeType, UUID> {

    List<FeeType> findBySocietyId(UUID societyId);

    List<FeeType> findBySocietyIdAndIsActiveTrue(UUID societyId);

    boolean existsBySocietyIdAndName(UUID societyId, String name);
}
