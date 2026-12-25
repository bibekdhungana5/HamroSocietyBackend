package com.hamrosociety.controller;

import com.hamrosociety.dto.request.EmergencyAlertRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.EmergencyAlertResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.EmergencyAlertService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/emergency-alerts")
@RequiredArgsConstructor
public class EmergencyAlertController {

    private final EmergencyAlertService emergencyAlertService;

    @GetMapping("/active")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<List<EmergencyAlertResponse>>> active() {
        return ResponseEntity.ok(ApiResponse.success("Active alerts", emergencyAlertService.active()));
    }

    @GetMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<EmergencyAlertResponse>>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("All alerts", emergencyAlertService.history(page, size)));
    }

    @PostMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<EmergencyAlertResponse>> send(@Valid @RequestBody EmergencyAlertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Alert sent", emergencyAlertService.send(request)));
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<EmergencyAlertResponse>> resolve(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Alert resolved", emergencyAlertService.resolve(id)));
    }
}
