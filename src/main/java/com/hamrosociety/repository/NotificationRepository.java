package com.hamrosociety.repository;

import com.hamrosociety.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findByMemberIdOrderByCreatedAtDesc(UUID memberId);

    List<Notification> findByMemberIdAndIsReadFalse(UUID memberId);

    long countByMemberIdAndIsReadFalse(UUID memberId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true, n.readAt = CURRENT_TIMESTAMP WHERE n.member.id = :memberId AND n.isRead = false")
    void markAllReadByMemberId(UUID memberId);

    Page<Notification> findByMemberIdOrderByCreatedAtDesc(UUID memberId, Pageable pageable);

    Optional<Notification> findByIdAndMemberId(UUID id, UUID memberId);
}
