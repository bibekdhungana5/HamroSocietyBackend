package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.NoticeRequest;
import com.hamrosociety.dto.request.PinRequest;
import com.hamrosociety.dto.response.NoticeResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.NoticeStatus;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.NoticeMapper;
import com.hamrosociety.model.Notice;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.NoticeRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.NoticeService;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.service.Interface.NotificationService.Message;
import com.hamrosociety.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private final NoticeRepository noticeRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final NotificationService notificationService;
    private final NoticeMapper noticeMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NoticeResponse> feed(int page, int size) {
        return PageResponse.of(noticeRepository
                .findFeed(currentUser.societyId(), LocalDateTime.now(), PageUtil.of(page, size))
                .map(noticeMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NoticeResponse> listAll(NoticeStatus status, int page, int size) {
        return PageResponse.of(noticeRepository
                .search(currentUser.societyId(), status, PageUtil.of(page, size))
                .map(noticeMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeResponse get(UUID noticeId) {
        Notice notice = noticeRepository.findByIdAndSocietyId(noticeId, currentUser.societyId())
                .filter(n -> currentUser.isManager() || isVisible(n))
                .orElseThrow(() -> ApiException.notFound("Notice"));
        return noticeMapper.toResponse(notice);
    }

    @Override
    @Transactional
    public NoticeResponse create(NoticeRequest request) {
        Notice notice = new Notice();
        notice.setSociety(societyRepository.getReferenceById(currentUser.societyId()));
        notice.setPublishedBy(me()); // the writer, until someone publishes it
        copy(notice, request);
        return noticeMapper.toResponse(noticeRepository.save(notice));
    }

    @Override
    @Transactional
    public NoticeResponse update(UUID noticeId, NoticeRequest request) {
        Notice notice = lockNotArchived(noticeId);
        copy(notice, request);
        return noticeMapper.toResponse(notice);
    }

    @Override
    @Transactional
    public NoticeResponse publish(UUID noticeId) {
        Notice notice = lockNotArchived(noticeId);
        LocalDateTime now = LocalDateTime.now();
        if (notice.getStatus() != NoticeStatus.DRAFT) {
            throw ApiException.conflict("This notice is already published");
        }
        if (notice.getExpiresAt() != null && !notice.getExpiresAt().isAfter(now)) {
            throw ApiException.conflict("The expiry time has passed. Please change it first");
        }
        notice.setStatus(NoticeStatus.PUBLISHED);
        notice.setPublishedAt(now);
        notice.setPublishedBy(me());

        notificationService.notifySociety(currentUser.societyId(), new Message(NotificationType.NOTICE,
                "New notice", notice.getTitle(), "NOTICE", notice.getId()));
        return noticeMapper.toResponse(notice);
    }

    @Override
    @Transactional
    public NoticeResponse pin(UUID noticeId, PinRequest request) {
        Notice notice = lockNotArchived(noticeId);
        notice.setPinned(request.pinned());
        return noticeMapper.toResponse(notice);
    }

    @Override
    @Transactional
    public NoticeResponse archive(UUID noticeId) {
        Notice notice = lockNotArchived(noticeId);
        notice.setStatus(NoticeStatus.ARCHIVED);
        notice.setPinned(false);
        return noticeMapper.toResponse(notice);
    }

    private void copy(Notice notice, NoticeRequest request) {
        notice.setTitle(request.title().trim());
        notice.setBody(request.body().trim());
        notice.setCategory(request.category());
        notice.setExpiresAt(request.expiresAt());
    }

    private boolean isVisible(Notice notice) {
        return notice.getStatus() == NoticeStatus.PUBLISHED
                && (notice.getExpiresAt() == null || notice.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    private Notice lockNotArchived(UUID noticeId) {
        Notice notice = noticeRepository.findByIdAndSocietyIdForUpdate(noticeId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Notice"));
        if (notice.getStatus() == NoticeStatus.ARCHIVED) {
            throw ApiException.conflict("This notice is archived");
        }
        return notice;
    }

    private SocietyMember me() {
        return societyMemberRepository.getReferenceById(currentUser.memberId());
    }
}
