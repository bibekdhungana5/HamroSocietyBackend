package com.hamrosociety.controller;

import com.hamrosociety.dto.request.HouseholdRequest;
import com.hamrosociety.dto.request.UpdateHouseholdRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.HouseholdResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.HouseholdService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/households")
@RequiredArgsConstructor
public class HouseholdController {

    private final HouseholdService householdService;

    @GetMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<HouseholdResponse>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) HouseholdStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Households", householdService.list(search, status, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<HouseholdResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Household", householdService.get(id)));
    }

    @PostMapping
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<HouseholdResponse>> create(@Valid @RequestBody HouseholdRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Household added", householdService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<HouseholdResponse>> update(@PathVariable UUID id,
                                                                 @Valid @RequestBody UpdateHouseholdRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Household saved", householdService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<Void>> remove(@PathVariable UUID id) {
        householdService.remove(id);
        return ResponseEntity.ok(ApiResponse.success("Household removed", null));
    }
}
