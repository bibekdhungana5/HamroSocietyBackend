package com.hamrosociety.controller;

import com.hamrosociety.dto.request.ExpenseRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.dto.response.TransactionResponse;
import com.hamrosociety.enums.ApprovalStatus;
import com.hamrosociety.enums.TransactionType;
import com.hamrosociety.security.Access;
import com.hamrosociety.service.Interface.TransactionService;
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

/** There is no edit or delete on purpose: an approved transaction must stay as it is. */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> list(
            @RequestParam(required = false) UUID fundId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Transactions",
                transactionService.list(fundId, type, status, page, size)));
    }

    @PostMapping("/expenses")
    @PreAuthorize(Access.MANAGER)
    public ResponseEntity<ApiResponse<TransactionResponse>> recordExpense(@Valid @RequestBody ExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expense saved", transactionService.recordExpense(request)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<TransactionResponse>> approve(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Expense approved", transactionService.approve(id)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize(Access.ADMIN)
    public ResponseEntity<ApiResponse<TransactionResponse>> reject(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Expense rejected", transactionService.reject(id)));
    }
}
