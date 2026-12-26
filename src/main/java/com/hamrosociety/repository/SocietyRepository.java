package com.hamrosociety.repository;

import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.model.Society;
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

public interface SocietyRepository extends JpaRepository<Society, UUID> {

    List<Society> findByStatus(SocietyStatus status);

    List<Society> findByRequestedById(UUID userId);

    List<Society> findByRequestedByIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);

    boolean existsByRequestedById(UUID userId);

    boolean existsByRequestedByIdAndStatus(UUID userId, SocietyStatus status);

    @EntityGraph(attributePaths = "requestedBy")
    @Query("""
            SELECT s FROM Society s
            WHERE s.deletedAt IS NULL
              AND (:status IS NULL OR s.status = :status)
            ORDER BY COALESCE(s.resubmittedAt, s.createdAt) DESC
            """)
    Page<Society> findForReview(SocietyStatus status, Pageable pageable);

    // Locks the row until the transaction ends, so two requests cannot change it together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Society s WHERE s.id = :id")
    Optional<Society> findByIdForUpdate(UUID id);
}
