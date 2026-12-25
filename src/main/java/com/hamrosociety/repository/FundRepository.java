package com.hamrosociety.repository;

import com.hamrosociety.model.Fund;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FundRepository extends JpaRepository<Fund, UUID> {

    List<Fund> findBySocietyId(UUID societyId);

    List<Fund> findBySocietyIdAndIsActiveTrue(UUID societyId);

    boolean existsBySocietyIdAndName(UUID societyId, String name);

    List<Fund> findBySocietyIdOrderByName(UUID societyId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Fund x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<Fund> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);
}
