package com.hamrosociety.repository;

import com.hamrosociety.model.FeeType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeTypeRepository extends JpaRepository<FeeType, UUID> {

    List<FeeType> findBySocietyId(UUID societyId);

    List<FeeType> findBySocietyIdAndIsActiveTrue(UUID societyId);

    boolean existsBySocietyIdAndName(UUID societyId, String name);

    List<FeeType> findBySocietyIdOrderByName(UUID societyId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM FeeType x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<FeeType> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);
}
