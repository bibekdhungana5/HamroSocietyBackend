package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.NoticeRequest;
import com.hamrosociety.dto.request.PinRequest;
import com.hamrosociety.dto.response.NoticeResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.NoticeStatus;

import java.util.UUID;

public interface NoticeService {

    /** Published and not expired: what every member sees. Pinned first. */
    PageResponse<NoticeResponse> feed(int page, int size);

    /** All notices, also drafts and archived. */
    PageResponse<NoticeResponse> listAll(NoticeStatus status, int page, int size);

    NoticeResponse get(UUID noticeId);

    NoticeResponse create(NoticeRequest request);

    NoticeResponse update(UUID noticeId, NoticeRequest request);

    NoticeResponse publish(UUID noticeId);

    NoticeResponse pin(UUID noticeId, PinRequest request);

    NoticeResponse archive(UUID noticeId);
}
