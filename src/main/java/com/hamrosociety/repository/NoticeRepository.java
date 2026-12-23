package com.hamrosociety.repository;

import com.hamrosociety.enums.NoticeStatus;
import com.hamrosociety.model.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NoticeRepository extends JpaRepository<Notice, UUID> {

    List<Notice> findBySocietyIdAndStatusOrderByIsPinnedDescCreatedAtDesc(UUID societyId, NoticeStatus status);

    List<Notice> findBySocietyIdAndIsPinnedTrue(UUID societyId);
}
