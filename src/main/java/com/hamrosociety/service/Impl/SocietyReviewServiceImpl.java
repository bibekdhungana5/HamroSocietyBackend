package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.RejectRequest;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.SocietyReviewResponse;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.event.SocietyReviewedEvent;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.SocietyMapper;
import com.hamrosociety.model.Society;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.FileStorageService;
import com.hamrosociety.service.Interface.SocietyReviewService;
import com.hamrosociety.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SocietyReviewServiceImpl implements SocietyReviewService {

    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final SocietyMapper societyMapper;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SocietyReviewResponse> list(SocietyStatus status, int page, int size) {
        return PageResponse.of(societyRepository.findForReview(status, PageUtil.of(page, size))
                .map(societyMapper::toReview));
    }

    @Override
    @Transactional(readOnly = true)
    public SocietyReviewResponse get(UUID societyId) {
        return societyMapper.toReview(find(societyId));
    }

    @Override
    @Transactional(readOnly = true)
    public Resource getDocument(UUID societyId) {
        return fileStorageService.load(find(societyId).getSupportingDocUrl());
    }

    @Override
    @Transactional
    public SocietyReviewResponse approve(UUID societyId) {
        Society society = lockPending(societyId);
        review(society, SocietyStatus.ACTIVE, null);

        User applicant = society.getRequestedBy();
        SocietyMember admin = new SocietyMember();
        admin.setSociety(society);
        admin.setUser(applicant);
        admin.setFullName(applicant.getFullName());
        admin.setPhone(applicant.getPhone());
        admin.setEmail(applicant.getEmail());
        admin.setRole(MemberRole.ADMIN);
        admin.setRegistrationStatus(RegistrationStatus.ACTIVE);
        admin.setJoinedOn(LocalDate.now());
        societyMemberRepository.save(admin);
        return societyMapper.toReview(society);
    }

    @Override
    @Transactional
    public SocietyReviewResponse reject(UUID societyId, RejectRequest request) {
        Society society = lockPending(societyId);
        review(society, SocietyStatus.REJECTED, request.reason().trim());
        return societyMapper.toReview(society);
    }

    private void review(Society society, SocietyStatus status, String reason) {
        society.setStatus(status);
        society.setReviewRemarks(reason);
        society.setReviewedAt(LocalDateTime.now());
        society.setReviewedBy(userRepository.getReferenceById(currentUser.userId()));

        User applicant = society.getRequestedBy();
        eventPublisher.publishEvent(new SocietyReviewedEvent(applicant.getEmail(), applicant.getFullName(),
                society.getName(), status == SocietyStatus.ACTIVE, reason));
    }

    private Society find(UUID societyId) {
        return societyRepository.findById(societyId).orElseThrow(() -> ApiException.notFound("Society"));
    }

    private Society lockPending(UUID societyId) {
        Society society = societyRepository.findByIdForUpdate(societyId)
                .orElseThrow(() -> ApiException.notFound("Society"));
        if (society.getStatus() != SocietyStatus.PENDING) {
            throw ApiException.conflict("This society is already reviewed");
        }
        return society;
    }
}
