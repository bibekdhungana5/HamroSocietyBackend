package com.hamrosociety.repository;

import com.hamrosociety.enums.NoticeStatus;
import com.hamrosociety.model.Notice;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NoticeRepository extends JpaRepository<Notice, UUID> {

    List<Notice> findBySocietyIdAndStatusOrderByIsPinnedDescCreatedAtDesc(UUID societyId, NoticeStatus status);

    List<Notice> findBySocietyIdAndIsPinnedTrue(UUID societyId);

    Optional<Notice> findByIdAndSocietyId(UUID id, UUID societyId);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Notice x WHERE x.id = :id AND x.society.id = :societyId")
    Optional<Notice> findByIdAndSocietyIdForUpdate(UUID id, UUID societyId);

    @EntityGraph(attributePaths = "publishedBy")
    @Query("""
            SELECT n FROM Notice n
            WHERE n.society.id = :societyId
              AND n.status = com.hamrosociety.enums.NoticeStatus.PUBLISHED
              AND (n.expiresAt IS NULL OR n.expiresAt > :now)
            ORDER BY n.isPinned DESC, n.publishedAt DESC
            """)
    Page<Notice> findFeed(UUID societyId, LocalDateTime now, Pageable pageable);

    @EntityGraph(attributePaths = "publishedBy")
    @Query("""
            SELECT n FROM Notice n
            WHERE n.society.id = :societyId AND (:status IS NULL OR n.status = :status)
            ORDER BY n.isPinned DESC, n.createdAt DESC
            """)
    Page<Notice> search(UUID societyId, NoticeStatus status, Pageable pageable);
}
