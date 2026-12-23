package com.hamrosociety.repository;

import com.hamrosociety.enums.AlertStatus;
import com.hamrosociety.model.EmergencyAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EmergencyAlertRepository extends JpaRepository<EmergencyAlert, UUID> {

    List<EmergencyAlert> findBySocietyIdOrderBySentAtDesc(UUID societyId);

    List<EmergencyAlert> findBySocietyIdAndStatus(UUID societyId, AlertStatus status);
}
