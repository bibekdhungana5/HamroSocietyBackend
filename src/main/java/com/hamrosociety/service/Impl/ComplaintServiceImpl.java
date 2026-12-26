package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.LocationPin;
import com.hamrosociety.dto.request.AssignComplaintRequest;
import com.hamrosociety.dto.request.ComplaintRequest;
import com.hamrosociety.dto.request.ComplaintStatusRequest;
import com.hamrosociety.dto.response.ComplaintResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.ComplaintPriority;
import com.hamrosociety.enums.ComplaintStatus;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.NotificationType;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.ComplaintMapper;
import com.hamrosociety.model.Complaint;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.ComplaintRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.ComplaintService;
import com.hamrosociety.service.Interface.NotificationService;
import com.hamrosociety.service.Interface.NotificationService.Message;
import com.hamrosociety.util.PageUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {

    /** From each status, where a complaint can go next. CLOSED and REJECTED are the end. */
    private static final Map<ComplaintStatus, Set<ComplaintStatus>> NEXT = Map.of(
            ComplaintStatus.OPEN, Set.of(ComplaintStatus.IN_PROGRESS, ComplaintStatus.REJECTED),
            ComplaintStatus.IN_PROGRESS, Set.of(ComplaintStatus.RESOLVED, ComplaintStatus.REJECTED),
            ComplaintStatus.RESOLVED, Set.of(ComplaintStatus.CLOSED),
            ComplaintStatus.CLOSED, Set.of(),
            ComplaintStatus.REJECTED, Set.of());

    private final ComplaintRepository complaintRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final NotificationService notificationService;
    private final ComplaintMapper complaintMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public ComplaintResponse submit(ComplaintRequest request) {
        Complaint complaint = new Complaint();
        complaint.setSociety(societyRepository.getReferenceById(currentUser.societyId()));
        complaint.setSubmittedBy(societyMemberRepository.getReferenceById(currentUser.memberId()));
        complaint.setCategory(request.category());
        complaint.setTitle(request.title().trim());
        complaint.setDescription(request.description().trim());
        complaint.setPriority(request.priority() == null ? ComplaintPriority.MEDIUM : request.priority());
        complaint.setPin(LocationPin.toPin(request.location()));
        return complaintMapper.toResponse(complaintRepository.saveAndFlush(complaint));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ComplaintResponse> myComplaints(int page, int size) {
        return search(null, currentUser.memberId(), page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ComplaintResponse> listAll(ComplaintStatus status, int page, int size) {
        return search(status, null, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintResponse get(UUID complaintId) {
        Complaint complaint = complaintRepository.findByIdAndSocietyId(complaintId, currentUser.societyId())
                .filter(c -> currentUser.isManager() || c.getSubmittedBy().getId().equals(currentUser.memberId()))
                .orElseThrow(() -> ApiException.notFound("Complaint"));
        return complaintMapper.toResponse(complaint);
    }

    @Override
    @Transactional
    public ComplaintResponse assign(UUID complaintId, AssignComplaintRequest request) {
        Complaint complaint = lock(complaintId);
        if (NEXT.get(complaint.getStatus()).isEmpty()) {
            throw ApiException.conflict("This complaint is already " + complaint.getStatus());
        }
        SocietyMember member = societyMemberRepository
                .findByIdAndSocietyIdAndDeletedAtIsNull(request.memberId(), currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Member"));
        if (member.getRole() == MemberRole.RESIDENT || member.getRegistrationStatus() != RegistrationStatus.ACTIVE) {
            throw ApiException.badRequest("Complaints can be assigned only to an active admin or committee member");
        }
        complaint.setAssignedTo(member);
        return complaintMapper.toResponse(complaint);
    }

    @Override
    @Transactional
    public ComplaintResponse changeStatus(UUID complaintId, ComplaintStatusRequest request) {
        Complaint complaint = lock(complaintId);
        ComplaintStatus next = request.status();
        if (!NEXT.get(complaint.getStatus()).contains(next)) {
            throw ApiException.conflict("A complaint cannot go from " + complaint.getStatus() + " to " + next);
        }

        if (next == ComplaintStatus.RESOLVED || next == ComplaintStatus.REJECTED) {
            String note = TextUtil.clean(request.resolutionNote());
            if (note == null) {
                throw ApiException.badRequest("A resolution note is required");
            }
            complaint.setResolutionNote(note);
        }
        if (next == ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(LocalDateTime.now());
        }
        complaint.setStatus(next);

        notificationService.notifyMember(complaint.getSubmittedBy(), new Message(NotificationType.COMPLAINT,
                "Your complaint is now " + next, complaint.getTitle(), "COMPLAINT", complaint.getId()));
        return complaintMapper.toResponse(complaint);
    }

    private PageResponse<ComplaintResponse> search(ComplaintStatus status, UUID submittedBy, int page, int size) {
        return PageResponse.of(complaintRepository
                .search(currentUser.societyId(), status, submittedBy, PageUtil.of(page, size))
                .map(complaintMapper::toResponse));
    }

    private Complaint lock(UUID complaintId) {
        return complaintRepository.findByIdAndSocietyIdForUpdate(complaintId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Complaint"));
    }
}
