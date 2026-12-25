package com.hamrosociety.controller;

import com.hamrosociety.dto.request.OpenVotingRequest;
import com.hamrosociety.dto.request.ProposalRequest;
import com.hamrosociety.dto.request.VoteRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.ProposalDetailResponse;
import com.hamrosociety.dto.response.ProposalResponse;
import com.hamrosociety.enums.ProposalStatus;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.ProposalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/proposals")
@RequiredArgsConstructor
public class ProposalController {

    private final ProposalService proposalService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<PageResponse<ProposalResponse>>> list(
            @RequestParam(required = false) ProposalStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Proposals", proposalService.list(status, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<ProposalDetailResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Proposal", proposalService.get(id)));
    }

    @PostMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<ProposalResponse>> create(@Valid @RequestBody ProposalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Draft saved", proposalService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<ProposalResponse>> update(@PathVariable UUID id,
                                                                @Valid @RequestBody ProposalRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Proposal saved", proposalService.update(id, request)));
    }

    @PostMapping("/{id}/open-voting")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<ProposalResponse>> openVoting(@PathVariable UUID id,
                                                                    @Valid @RequestBody OpenVotingRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Voting opened", proposalService.openVoting(id, request)));
    }

    @PostMapping("/{id}/votes")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<Void>> vote(@PathVariable UUID id, @Valid @RequestBody VoteRequest request) {
        proposalService.vote(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Vote saved", null));
    }
}
