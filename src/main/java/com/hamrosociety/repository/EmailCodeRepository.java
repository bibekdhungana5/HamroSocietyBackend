package com.hamrosociety.repository;

import com.hamrosociety.model.EmailCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface EmailCodeRepository extends JpaRepository<EmailCode, UUID> {

    // Most recent unused (not expired, not used) code for this email — for OTP validation
    @Query("SELECT e FROM EmailCode e WHERE e.email = :email AND e.usedAt IS NULL AND e.expiresAt > :now ORDER BY e.createdAt DESC LIMIT 1")
    Optional<EmailCode> findNewestUnusedByEmail(String email, LocalDateTime now);

    // Same as above, but locks the row so two requests cannot try the same code together
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EmailCode e WHERE e.email = :email AND e.usedAt IS NULL AND e.expiresAt > :now ORDER BY e.createdAt DESC LIMIT 1")
    Optional<EmailCode> findNewestUnusedByEmailForUpdate(String email, LocalDateTime now);

    // Cancel older codes, so only the newest one works
    @Modifying
    @Query("UPDATE EmailCode e SET e.usedAt = :now WHERE e.email = :email AND e.usedAt IS NULL")
    void cancelUnusedByEmail(String email, LocalDateTime now);

    // Count codes sent to this email after a point in time — for rate-limiting OTP sends
    long countByEmailAndCreatedAtAfter(String email, LocalDateTime since);
}
