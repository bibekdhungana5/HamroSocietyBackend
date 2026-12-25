package com.hamrosociety.event;

import com.hamrosociety.exception.ApiException;
import com.hamrosociety.service.Interface.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class SocietyReviewedListener {

    private final EmailService emailService;

    /** Runs only after the data is saved. If the email fails, the decision stays. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendEmail(SocietyReviewedEvent event) {
        try {
            if (event.approved()) {
                emailService.sendSocietyApproved(event.to(), event.applicantName(), event.societyName());
            } else {
                emailService.sendSocietyRejected(event.to(), event.applicantName(), event.societyName(), event.reason());
            }
        } catch (ApiException e) {
            log.error("Review email was not sent for society {}", event.societyName());
        }
    }
}
