package com.hamrosociety.controller;

import com.hamrosociety.dto.request.AssignComplaintRequest;
import com.hamrosociety.dto.request.ComplaintRequest;
import com.hamrosociety.dto.request.ComplaintStatusRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.ComplaintResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.ComplaintStatus;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.ComplaintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;

    @PostMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<ComplaintResponse>> submit(@Valid @RequestBody ComplaintRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Complaint sent", complaintService.submit(request)));
    }

    @GetMapping("/mine")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<PageResponse<ComplaintResponse>>> myComplaints(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Your complaints", complaintService.myComplaints(page, size)));
    }

    @GetMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<ComplaintResponse>>> listAll(
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Complaints", complaintService.listAll(status, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<ComplaintResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Complaint", complaintService.get(id)));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<ComplaintResponse>> assign(@PathVariable UUID id,
                                                                 @Valid @RequestBody AssignComplaintRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Complaint assigned", complaintService.assign(id, request)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<ComplaintResponse>> changeStatus(@PathVariable UUID id,
                                                                       @Valid @RequestBody ComplaintStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Status changed", complaintService.changeStatus(id, request)));
    }
}
