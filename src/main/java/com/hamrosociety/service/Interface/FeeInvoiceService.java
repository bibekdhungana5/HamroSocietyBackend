package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.CreateInvoicesRequest;
import com.hamrosociety.dto.response.CreateInvoicesResponse;
import com.hamrosociety.dto.response.InvoiceResponse;
import com.hamrosociety.dto.response.PageResponse;
import com.hamrosociety.enums.InvoiceStatus;

import java.util.UUID;

public interface FeeInvoiceService {

    PageResponse<InvoiceResponse> list(InvoiceStatus status, UUID householdId, UUID feeTypeId, int page, int size);

    PageResponse<InvoiceResponse> myInvoices(int page, int size);

    /** Residents can open only invoices of their own household. */
    InvoiceResponse get(UUID invoiceId);

    CreateInvoicesResponse createForAllHouseholds(CreateInvoicesRequest request);

    /** Called every day by InvoiceScheduler. Returns how many invoices became OVERDUE. */
    int markOverdue();
}
