package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.RejectRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.SocietyReviewResponse;
import com.hamrosociety.enums.SocietyStatus;
import org.springframework.core.io.Resource;

import java.util.UUID;

public interface SocietyReviewService {

    PageResponse<SocietyReviewResponse> list(SocietyStatus status, int page, int size);

    SocietyReviewResponse get(UUID societyId);

    Resource getDocument(UUID societyId);

    /** Also works for a society that was rejected before. */
    SocietyReviewResponse approve(UUID societyId);

    /** Also works for an approved society: its members lose access until it is approved again. */
    SocietyReviewResponse reject(UUID societyId, RejectRequest request);

    /** Hides the society from everyone. Its data stays in the database. */
    void delete(UUID societyId);
}
