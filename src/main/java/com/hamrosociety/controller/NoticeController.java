package com.hamrosociety.controller;

import com.hamrosociety.dto.request.NoticeRequest;
import com.hamrosociety.dto.request.PinRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.NoticeResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.NoticeStatus;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.NoticeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<PageResponse<NoticeResponse>>> feed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Notices", noticeService.feed(page, size)));
    }

    @GetMapping("/all")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<NoticeResponse>>> listAll(
            @RequestParam(required = false) NoticeStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("All notices", noticeService.listAll(status, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<NoticeResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Notice", noticeService.get(id)));
    }

    @PostMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<NoticeResponse>> create(@Valid @RequestBody NoticeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Draft saved", noticeService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<NoticeResponse>> update(@PathVariable UUID id,
                                                              @Valid @RequestBody NoticeRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Notice saved", noticeService.update(id, request)));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<NoticeResponse>> publish(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Notice published", noticeService.publish(id)));
    }

    @PatchMapping("/{id}/pin")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<NoticeResponse>> pin(@PathVariable UUID id, @Valid @RequestBody PinRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Notice saved", noticeService.pin(id, request)));
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<NoticeResponse>> archive(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Notice archived", noticeService.archive(id)));
    }
}
