package com.hamrosociety.repository;

import com.hamrosociety.model.Fund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FundRepository extends JpaRepository<Fund, UUID> {

    List<Fund> findBySocietyId(UUID societyId);

    List<Fund> findBySocietyIdAndIsActiveTrue(UUID societyId);

    boolean existsBySocietyIdAndName(UUID societyId, String name);
}
