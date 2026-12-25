package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.response.NotificationResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.NotificationMapper;
import com.hamrosociety.model.Notification;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.NotificationRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.util.PageUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Saves notifications in the same transaction as the change they are about. */
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final NotificationMapper notificationMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public void notifyMember(SocietyMember member, Message message) {
        save(List.of(member), message);
    }

    @Override
    @Transactional
    public void notifyHousehold(UUID householdId, Message message) {
        save(societyMemberRepository.findActiveByHouseholdId(householdId), message);
    }

    @Override
    @Transactional
    public void notifySociety(UUID societyId, Message message) {
        save(societyMemberRepository.findActiveBySocietyId(societyId), message);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> myNotifications(int page, int size) {
        return PageResponse.of(notificationRepository
                .findByMemberIdOrderByCreatedAtDesc(currentUser.memberId(), PageUtil.of(page, size))
                .map(notificationMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public long myUnreadCount() {
        return notificationRepository.countByMemberIdAndIsReadFalse(currentUser.memberId());
    }

    @Override
    @Transactional
    public void markRead(UUID notificationId) {
        Notification notification = notificationRepository
                .findByIdAndMemberId(notificationId, currentUser.memberId())
                .orElseThrow(() -> ApiException.notFound("Notification"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
        }
    }

    @Override
    @Transactional
    public void markAllRead() {
        notificationRepository.markAllReadByMemberId(currentUser.memberId());
    }

    private void save(List<SocietyMember> members, Message message) {
        List<Notification> notifications = members.stream().map(member -> {
            Notification notification = new Notification();
            notification.setSociety(member.getSociety());
            notification.setMember(member);
            notification.setNotifType(message.type());
            notification.setTitle(TextUtil.shorten(message.title(), 200));
            notification.setBody(TextUtil.shorten(message.body(), 500));
            notification.setRefType(message.refType());
            notification.setRefId(message.refId());
            return notification;
        }).toList();
        notificationRepository.saveAll(notifications);
    }
}
