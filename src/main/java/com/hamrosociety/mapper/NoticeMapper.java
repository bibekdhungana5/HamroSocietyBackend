package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.NoticeResponse;
import com.hamrosociety.model.Notice;
import org.springframework.stereotype.Component;

@Component
public class NoticeMapper {

    public NoticeResponse toResponse(Notice notice) {
        return new NoticeResponse(
                notice.getId(),
                notice.getTitle(),
                notice.getBody(),
                notice.getCategory(),
                notice.isPinned(),
                notice.getStatus(),
                notice.getPublishedBy().getFullName(),
                notice.getPublishedAt(),
                notice.getExpiresAt()
        );
    }
}
