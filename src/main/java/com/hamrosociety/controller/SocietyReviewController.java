package com.hamrosociety.controller;

import com.hamrosociety.dto.request.RejectRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.SocietyReviewResponse;
import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.SocietyReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/developer/societies")
@RequiredArgsConstructor
@PreAuthorize(Access.DEVELOPER)
public class SocietyReviewController {

    private final SocietyReviewService reviewService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<SocietyReviewResponse>>> list(
            @RequestParam(required = false) SocietyStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Societies", reviewService.list(status, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SocietyReviewResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Society", reviewService.get(id)));
    }

    @GetMapping("/{id}/document")
    public ResponseEntity<Resource> document(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("registration.pdf").build().toString())
                .body(reviewService.getDocument(id));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<SocietyReviewResponse>> approve(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Society approved", reviewService.approve(id)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<SocietyReviewResponse>> reject(@PathVariable UUID id,
                                                                     @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Society rejected", reviewService.reject(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        reviewService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Society deleted", null));
    }
}
