package com.hamrosociety.Scheduler;

import com.hamrosociety.service.Interface.ProposalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class VotingScheduler {

    private final ProposalService proposalService;

    /** Every minute. Each proposal is decided alone, so one error does not stop the others. */
    @Scheduled(cron = "0 * * * * *")
    public void decideEndedVotings() {
        for (UUID proposalId : proposalService.findEndedVotings()) {
            try {
                proposalService.decideResult(proposalId);
            } catch (RuntimeException e) {
                log.error("Could not decide proposal {}", proposalId, e);
            }
        }
    }
}
