package com.hamrosociety.Scheduler;

import com.hamrosociety.service.Interface.FeeInvoiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceScheduler {

    private final FeeInvoiceService feeInvoiceService;

    /** Every day at 00:10. */
    @Scheduled(cron = "0 10 0 * * *")
    public void markOverdueInvoices() {
        log.info("Invoices marked OVERDUE: {}", feeInvoiceService.markOverdue());
    }
}
