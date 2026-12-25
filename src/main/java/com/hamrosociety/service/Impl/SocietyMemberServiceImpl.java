package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.ChangeRoleRequest;
import com.hamrosociety.dto.request.MemberRequest;
import com.hamrosociety.dto.response.MemberResponse;
import com.hamrosociety.dto.response.MemberSummaryResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.SocietyMemberMapper;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.Society;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.HouseholdRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.SocietyMemberService;
import com.hamrosociety.util.ContactUtil;
import com.hamrosociety.util.PageUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SocietyMemberServiceImpl implements SocietyMemberService {

    private final SocietyMemberRepository societyMemberRepository;
    private final HouseholdRepository householdRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberMapper societyMemberMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MemberResponse> list(String search, MemberRole role, UUID householdId, int page, int size) {
        return PageResponse.of(societyMemberRepository
                .search(currentUser.societyId(), TextUtil.searchPattern(search), role, householdId, PageUtil.of(page, size))
                .map(societyMemberMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MemberSummaryResponse> directory(String search, int page, int size) {
        return PageResponse.of(societyMemberRepository
                .searchByName(currentUser.societyId(), TextUtil.searchPattern(search), PageUtil.of(page, size))
                .map(societyMemberMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse get(UUID memberId) {
        return societyMemberMapper.toResponse(find(memberId));
    }

    /** A removed member with the same phone is restored, because the database allows each phone once. */
    @Override
    @Transactional
    public MemberResponse add(MemberRequest request) {
        Society society = lockSociety();
        String phone = ContactUtil.normalizePhone(request.phone());
        String email = ContactUtil.normalizeEmail(request.email());

        SocietyMember member = societyMemberRepository.findBySocietyIdAndPhone(society.getId(), phone)
                .orElseGet(SocietyMember::new);
        if (member.getId() != null && member.getDeletedAt() == null) {
            throw phoneUsed();
        }
        checkEmailIsFree(email, member.getId());

        member.setSociety(society);
        member.setUser(null); // linked again at the next login, when phone and email both match
        member.setPhone(phone);
        member.setEmail(email);
        member.setRole(MemberRole.RESIDENT);
        member.setCommitteePosition(null);
        member.setRegistrationStatus(RegistrationStatus.PRE_REGISTERED);
        member.setDeletedAt(null);
        copyDetails(member, request);
        return societyMemberMapper.toResponse(societyMemberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse update(UUID memberId, MemberRequest request) {
        lockSociety();
        SocietyMember member = find(memberId);
        String phone = ContactUtil.normalizePhone(request.phone());
        String email = ContactUtil.normalizeEmail(request.email());

        if (!phone.equals(member.getPhone()) || !email.equals(member.getEmail())) {
            if (member.getUser() != null) {
                throw ApiException.conflict("Phone and email cannot change after the member has logged in");
            }
            societyMemberRepository.findBySocietyIdAndPhone(currentUser.societyId(), phone)
                    .filter(other -> !other.getId().equals(memberId))
                    .ifPresent(other -> {
                        throw phoneUsed();
                    });
            checkEmailIsFree(email, memberId);
            member.setPhone(phone);
            member.setEmail(email);
        }
        copyDetails(member, request);
        return societyMemberMapper.toResponse(member);
    }

    @Override
    @Transactional
    public MemberResponse changeRole(UUID memberId, ChangeRoleRequest request) {
        lockSociety();
        SocietyMember member = find(memberId);
        if (request.role() != MemberRole.ADMIN) {
            checkNotLastAdmin(member);
        }
        member.setRole(request.role());
        member.setCommitteePosition(request.role() == MemberRole.RESIDENT
                ? null : TextUtil.clean(request.committeePosition()));
        return societyMemberMapper.toResponse(member);
    }

    @Override
    @Transactional
    public void remove(UUID memberId) {
        lockSociety();
        SocietyMember member = find(memberId);
        checkNotLastAdmin(member);
        leaveHouseholdHead(member);
        member.setHousehold(null);
        member.setDeletedAt(LocalDateTime.now());
        member.setRegistrationStatus(RegistrationStatus.LEFT);
    }

    /**
     * Must be the first query of the transaction. MySQL takes its "picture" of the data at the first normal
     * SELECT, so locking first makes sure we count the admins after the other request has finished.
     */
    private Society lockSociety() {
        return societyRepository.findByIdForUpdate(currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Society"));
    }

    private void checkNotLastAdmin(SocietyMember member) {
        boolean isActiveAdmin = member.getRole() == MemberRole.ADMIN
                && member.getRegistrationStatus() == RegistrationStatus.ACTIVE;
        if (isActiveAdmin && societyMemberRepository.countActiveAdmins(currentUser.societyId()) <= 1) {
            throw ApiException.conflict("The society must keep at least one admin");
        }
    }

    private void copyDetails(SocietyMember member, MemberRequest request) {
        Household household = request.householdId() == null ? null : lockHousehold(request.householdId());
        UUID oldId = member.getHousehold() == null ? null : member.getHousehold().getId();
        if (oldId != null && !oldId.equals(request.householdId())) {
            leaveHouseholdHead(member);
        }

        member.setHousehold(household);
        member.setFullName(request.fullName().trim());
        member.setGender(request.gender());
        member.setDateOfBirth(request.dateOfBirth());
        member.setCitizenshipNo(TextUtil.clean(request.citizenshipNo()));
        member.setRelationToHead(TextUtil.clean(request.relationToHead()));
        member.setJoinedOn(request.joinedOn());
    }

    /** Someone who leaves the household cannot stay its head. */
    private void leaveHouseholdHead(SocietyMember member) {
        Household household = member.getHousehold();
        if (household != null && household.getHeadMember() != null
                && household.getHeadMember().getId().equals(member.getId())) {
            household.setHeadMember(null);
        }
    }

    private void checkEmailIsFree(String email, UUID ownId) {
        boolean used = societyMemberRepository
                .findBySocietyIdAndEmailAndDeletedAtIsNull(currentUser.societyId(), email).stream()
                .anyMatch(other -> !other.getId().equals(ownId));
        if (used) {
            throw ApiException.conflict("This email is already used by another member");
        }
    }

    private SocietyMember find(UUID memberId) {
        return societyMemberRepository.findByIdAndSocietyIdAndDeletedAtIsNull(memberId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Member"));
    }

    private Household lockHousehold(UUID householdId) {
        return householdRepository.findByIdAndSocietyIdForUpdate(householdId, currentUser.societyId())
                .filter(household -> household.getDeletedAt() == null)
                .orElseThrow(() -> ApiException.notFound("Household"));
    }

    private ApiException phoneUsed() {
        return ApiException.conflict("This phone is already used by another member");
    }
}
