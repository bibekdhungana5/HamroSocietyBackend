package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.HouseholdRequest;
import com.hamrosociety.dto.request.UpdateHouseholdRequest;
import com.hamrosociety.dto.response.HouseholdResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.HouseholdMapper;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.HouseholdRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.HouseholdService;
import com.hamrosociety.util.PageUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HouseholdServiceImpl implements HouseholdService {

    private final HouseholdRepository householdRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final SocietyRepository societyRepository;
    private final HouseholdMapper householdMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<HouseholdResponse> list(String search, HouseholdStatus status, int page, int size) {
        return PageResponse.of(householdRepository
                .search(currentUser.societyId(), TextUtil.searchPattern(search), status, PageUtil.of(page, size))
                .map(householdMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public HouseholdResponse get(UUID householdId) {
        return householdMapper.toResponse(find(householdId));
    }

    /** A removed household with the same number is restored, because the database allows each number once. */
    @Override
    @Transactional
    public HouseholdResponse create(HouseholdRequest request) {
        UUID societyId = currentUser.societyId();
        String householdNo = request.householdNo().trim();
        Household household = householdRepository.findBySocietyIdAndHouseholdNo(societyId, householdNo)
                .orElseGet(Household::new);
        if (household.getId() != null && household.getDeletedAt() == null) {
            throw numberUsed();
        }

        household.setSociety(societyRepository.getReferenceById(societyId));
        household.setHouseholdNo(householdNo);
        household.setHouseNumber(TextUtil.clean(request.houseNumber()));
        household.setOwnershipType(request.ownershipType());
        household.setStatus(HouseholdStatus.ACTIVE);
        household.setHeadMember(null);
        household.setDeletedAt(null);
        return householdMapper.toResponse(householdRepository.save(household));
    }

    @Override
    @Transactional
    public HouseholdResponse update(UUID householdId, UpdateHouseholdRequest request) {
        Household household = find(householdId);
        String householdNo = request.householdNo().trim();
        householdRepository.findBySocietyIdAndHouseholdNo(currentUser.societyId(), householdNo)
                .filter(other -> !other.getId().equals(householdId))
                .ifPresent(other -> {
                    throw numberUsed();
                });

        household.setHouseholdNo(householdNo);
        household.setHouseNumber(TextUtil.clean(request.houseNumber()));
        household.setOwnershipType(request.ownershipType());
        household.setStatus(request.status());
        household.setHeadMember(request.headMemberId() == null ? null : findHead(household, request.headMemberId()));
        return householdMapper.toResponse(household);
    }

    @Override
    @Transactional
    public void remove(UUID householdId) {
        // Locked, so nobody can add a member to it at the same moment
        Household household = householdRepository.findByIdAndSocietyIdForUpdate(householdId, currentUser.societyId())
                .filter(h -> h.getDeletedAt() == null)
                .orElseThrow(() -> ApiException.notFound("Household"));
        if (societyMemberRepository.existsByHouseholdIdAndDeletedAtIsNull(householdId)) {
            throw ApiException.conflict("Move or remove the members of this household first");
        }
        household.setDeletedAt(LocalDateTime.now());
        household.setStatus(HouseholdStatus.INACTIVE);
        household.setHeadMember(null);
    }

    private Household find(UUID householdId) {
        return householdRepository.findByIdAndSocietyIdAndDeletedAtIsNull(householdId, currentUser.societyId())
                .orElseThrow(() -> ApiException.notFound("Household"));
    }

    private SocietyMember findHead(Household household, UUID memberId) {
        return societyMemberRepository.findByIdAndSocietyIdAndDeletedAtIsNull(memberId, currentUser.societyId())
                .filter(member -> member.getHousehold() != null
                        && member.getHousehold().getId().equals(household.getId()))
                .orElseThrow(() -> ApiException.badRequest("The head must be a member of this household"));
    }

    private ApiException numberUsed() {
        return ApiException.conflict("This household number is already used");
    }
}
