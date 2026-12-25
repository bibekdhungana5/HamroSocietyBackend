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

    SocietyReviewResponse approve(UUID societyId);

    SocietyReviewResponse reject(UUID societyId, RejectRequest request);
}
