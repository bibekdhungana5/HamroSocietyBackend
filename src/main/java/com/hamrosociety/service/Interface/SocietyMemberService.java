package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.ChangeRoleRequest;
import com.hamrosociety.dto.request.MemberRequest;
import com.hamrosociety.dto.response.MemberResponse;
import com.hamrosociety.dto.response.MemberSummaryResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.MemberRole;

import java.util.UUID;

public interface SocietyMemberService {

    PageResponse<MemberResponse> list(String search, MemberRole role, UUID householdId, int page, int size);

    /** Names, roles and household numbers only. Every member can use it. */
    PageResponse<MemberSummaryResponse> directory(String search, int page, int size);

    MemberResponse get(UUID memberId);

    MemberResponse add(MemberRequest request);

    MemberResponse update(UUID memberId, MemberRequest request);

    MemberResponse changeRole(UUID memberId, ChangeRoleRequest request);

    void remove(UUID memberId);
}
