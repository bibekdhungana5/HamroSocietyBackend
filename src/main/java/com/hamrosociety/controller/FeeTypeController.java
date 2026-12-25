package com.hamrosociety.controller;

import com.hamrosociety.dto.request.FeeTypeRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.FeeTypeResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.FeeTypeService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/fee-types")
@RequiredArgsConstructor
@PreAuthorize(Access.MANAGER)
public class FeeTypeController {

    private final FeeTypeService feeTypeService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FeeTypeResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Fee types", feeTypeService.list()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FeeTypeResponse>> create(@Valid @RequestBody FeeTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Fee type added", feeTypeService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FeeTypeResponse>> update(@PathVariable UUID id,
                                                               @Valid @RequestBody FeeTypeRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Fee type saved", feeTypeService.update(id, request)));
    }
}
