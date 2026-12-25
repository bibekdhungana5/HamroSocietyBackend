package com.hamrosociety.controller;

import com.hamrosociety.dto.request.FundRequest;
import com.hamrosociety.dto.request.UpdateFundRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.FundResponse;
import com.hamrosociety.dto.response.FundSummaryResponse;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.FundService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/funds")
@RequiredArgsConstructor
public class FundController {

    private final FundService fundService;

    @GetMapping
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<List<FundResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Funds", fundService.list()));
    }

    @GetMapping("/summary")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<FundSummaryResponse>> summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success("Income and expense", fundService.summary(from, to)));
    }

    @PostMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<FundResponse>> create(@Valid @RequestBody FundRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Fund added", fundService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<FundResponse>> update(@PathVariable UUID id,
                                                            @Valid @RequestBody UpdateFundRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Fund saved", fundService.update(id, request)));
    }
}
