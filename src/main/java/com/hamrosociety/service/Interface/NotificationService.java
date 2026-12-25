package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.response.NotificationResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.model.SocietyMember;

import java.util.UUID;

public interface NotificationService {

    /** What the notification is about. refType and refId tell the app which page to open. */
    record Message(NotificationType type, String title, String body, String refType, UUID refId) {
    }

    void notifyMember(SocietyMember member, Message message);

    /** All ACTIVE members of one household. */
    void notifyHousehold(UUID householdId, Message message);

    /** All ACTIVE members of the society. */
    void notifySociety(UUID societyId, Message message);

    PageResponse<NotificationResponse> myNotifications(int page, int size);

    long myUnreadCount();

    void markRead(UUID notificationId);

    void markAllRead();
}
