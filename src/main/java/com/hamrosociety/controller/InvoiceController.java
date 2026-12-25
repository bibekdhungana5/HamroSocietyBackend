package com.hamrosociety.controller;

import com.hamrosociety.dto.request.CreateInvoicesRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.CreateInvoicesResponse;
import com.hamrosociety.dto.response.InvoiceResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.InvoiceStatus;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.FeeInvoiceService;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final FeeInvoiceService feeInvoiceService;

    @GetMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<InvoiceResponse>>> list(
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) UUID householdId,
            @RequestParam(required = false) UUID feeTypeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Invoices",
                feeInvoiceService.list(status, householdId, feeTypeId, page, size)));
    }

    @GetMapping("/mine")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<PageResponse<InvoiceResponse>>> myInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Invoices of your household", feeInvoiceService.myInvoices(page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Access.MEMBER)
    public ResponseEntity<ApiResponse<InvoiceResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Invoice", feeInvoiceService.get(id)));
    }

    @PostMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<CreateInvoicesResponse>> create(@Valid @RequestBody CreateInvoicesRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Invoices created", feeInvoiceService.createForAllHouseholds(request)));
    }
}
