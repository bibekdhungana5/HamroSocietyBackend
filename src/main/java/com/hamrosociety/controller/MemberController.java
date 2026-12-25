package com.hamrosociety.controller;

import com.hamrosociety.dto.request.ChangeRoleRequest;
import com.hamrosociety.dto.request.MemberRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.MemberResponse;
import com.hamrosociety.dto.response.MemberSummaryResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.SocietyMemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final SocietyMemberService memberService;

    @GetMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<MemberResponse>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) MemberRole role,
            @RequestParam(required = false) UUID householdId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Members",
                memberService.list(search, role, householdId, page, size)));
    }

    @GetMapping("/directory")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<PageResponse<MemberSummaryResponse>>> directory(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Members", memberService.directory(search, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<MemberResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Member", memberService.get(id)));
    }

    @PostMapping
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<MemberResponse>> add(@Valid @RequestBody MemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Member added", memberService.add(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<MemberResponse>> update(@PathVariable UUID id,
                                                              @Valid @RequestBody MemberRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Member saved", memberService.update(id, request)));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<MemberResponse>> changeRole(@PathVariable UUID id,
                                                                  @Valid @RequestBody ChangeRoleRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Role changed", memberService.changeRole(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable UUID id) {
        memberService.remove(id);
        return ResponseEntity.ok(ApiResponse.success("Member removed", null));
    }
}
