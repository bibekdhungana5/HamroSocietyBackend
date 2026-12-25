package com.hamrosociety.repository;

import com.hamrosociety.enums.AlertStatus;
import com.hamrosociety.model.EmergencyAlert;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmergencyAlertRepository extends JpaRepository<EmergencyAlert, UUID> {

    List<EmergencyAlert> findBySocietyIdOrderBySentAtDesc(UUID societyId);

    List<EmergencyAlert> findBySocietyIdAndStatus(UUID societyId, AlertStatus status);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM EmergencyAlert x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<EmergencyAlert> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    @EntityGraph(attributePaths = "sentBy")
    List<EmergencyAlert> findBySocietyIdAndStatusOrderBySentAtDesc(UUID societyId, AlertStatus status);

    @EntityGraph(attributePaths = "sentBy")
    Page<EmergencyAlert> findBySocietyIdOrderBySentAtDesc(UUID societyId, Pageable pageable);
}
