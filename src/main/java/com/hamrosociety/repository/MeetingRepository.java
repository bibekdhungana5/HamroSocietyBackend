package com.hamrosociety.repository;

import com.hamrosociety.enums.MeetingStatus;
import com.hamrosociety.model.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MeetingRepository extends JpaRepository<Meeting, UUID> {

    List<Meeting> findBySocietyId(UUID societyId);

    List<Meeting> findBySocietyIdAndStatus(UUID societyId, MeetingStatus status);
}
