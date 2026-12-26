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
        Society society = lock(societyId);
        if (society.getStatus() == SocietyStatus.ACTIVE) {
            throw ApiException.conflict("This society is already approved");
        }
        review(society, SocietyStatus.ACTIVE, null);
        // A society that was approved before still has its admins
        if (societyMemberRepository.countActiveAdmins(societyId) == 0) {
            makeApplicantAdmin(society);
        }
        return societyMapper.toReview(society);
    }

    private void makeApplicantAdmin(Society society) {
        User applicant = society.getRequestedBy();
        // The database allows each user and each phone only once per society
        SocietyMember admin = societyMemberRepository.findBySocietyIdAndUserId(society.getId(), applicant.getId())
                .or(() -> societyMemberRepository.findBySocietyIdAndPhone(society.getId(), applicant.getPhone()))
                .orElseGet(SocietyMember::new);
        admin.setSociety(society);
        admin.setUser(applicant);
        admin.setFullName(applicant.getFullName());
        admin.setPhone(applicant.getPhone());
        admin.setEmail(applicant.getEmail());
        admin.setRole(MemberRole.ADMIN);
        admin.setRegistrationStatus(RegistrationStatus.ACTIVE);
        admin.setDeletedAt(null);
        if (admin.getJoinedOn() == null) {
            admin.setJoinedOn(LocalDate.now());
        }
        societyMemberRepository.save(admin);
    }

    @Override
    @Transactional
    public SocietyReviewResponse reject(UUID societyId, RejectRequest request) {
        Society society = lock(societyId);
        if (society.getStatus() == SocietyStatus.REJECTED) {
            throw ApiException.conflict("This society is already rejected");
        }
        review(society, SocietyStatus.REJECTED, request.reason().trim());
        return societyMapper.toReview(society);
    }

    /** SUSPENDED also blocks its members, because only an ACTIVE society can be opened. */
    @Override
    @Transactional
    public void delete(UUID societyId) {
        Society society = lock(societyId);
        society.setStatus(SocietyStatus.SUSPENDED);
        society.setDeletedAt(LocalDateTime.now());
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
        return societyRepository.findById(societyId).filter(society -> society.getDeletedAt() == null)
                .orElseThrow(() -> ApiException.notFound("Society"));
    }

    private Society lock(UUID societyId) {
        return societyRepository.findByIdForUpdate(societyId).filter(society -> society.getDeletedAt() == null)
                .orElseThrow(() -> ApiException.notFound("Society"));
    }
}
