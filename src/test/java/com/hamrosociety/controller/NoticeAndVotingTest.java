package com.hamrosociety.controller;

import com.hamrosociety.ApiTestBase;
import com.hamrosociety.Scheduler.VotingScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

class NoticeAndVotingTest extends ApiTestBase {

    @Autowired private VotingScheduler votingScheduler;

    private TestSociety a;
    private TestSociety b;

    @BeforeEach
    void setUp() {
        a = newSociety("A");
        b = newSociety("B");
    }

    // ---------- notices ----------

    @Test
    void residentsSeeOnlyPublishedAndNotExpiredNotices() throws Exception {
        String id = notice("Water cut");
        String url = "/api/notices/" + id;
        assertThat(get(a.residentToken(), "/api/notices").items()).isEmpty();
        assertThat(get(a.residentToken(), url).status()).isEqualTo(404);
        assertThat(get(a.adminToken(), url).status()).isEqualTo(200);

        assertThat(post(a.adminToken(), url + "/publish", null).status()).isEqualTo(200);
        assertThat(post(a.adminToken(), url + "/publish", null).status()).isEqualTo(409);
        assertThat(get(a.residentToken(), "/api/notices").items()).hasSize(1);
        assertThat(notificationCount(a.resident())).isEqualTo(1);
        assertThat(notificationCount(b.resident())).isZero();

        jdbc.update("UPDATE notices SET expires_at = ?", LocalDateTime.now().minusMinutes(1));
        assertThat(get(a.residentToken(), "/api/notices").items()).isEmpty();
        assertThat(get(a.residentToken(), url).status()).isEqualTo(404);
        assertThat(get(a.committeeToken(), "/api/notices/all?status=PUBLISHED").items()).hasSize(1);
    }

    @Test
    void pinnedNoticesComeFirstAndArchivedOnesDisappear() throws Exception {
        String first = notice("First");
        String second = notice("Second");
        post(a.adminToken(), "/api/notices/" + first + "/publish", null);
        post(a.adminToken(), "/api/notices/" + second + "/publish", null);
        assertThat(get(a.residentToken(), "/api/notices").items().get(0).get("title").asText()).isEqualTo("Second");
        patch(a.adminToken(), "/api/notices/" + first + "/pin", Map.of("pinned", true));
        assertThat(get(a.residentToken(), "/api/notices").items().get(0).get("title").asText()).isEqualTo("First");
        assertThat(post(a.adminToken(), "/api/notices/" + first + "/archive", null).status()).isEqualTo(200);
        assertThat(get(a.residentToken(), "/api/notices").items()).hasSize(1);
        assertThat(patch(a.adminToken(), "/api/notices/" + first + "/pin", Map.of("pinned", true)).status()).isEqualTo(409);
    }

    @Test
    void noticesAreProtected() throws Exception {
        String url = "/api/notices/" + notice("Private");
        assertThat(get(b.adminToken(), url).status()).isEqualTo(404);
        assertThat(post(b.adminToken(), url + "/publish", null).status()).isEqualTo(404);
        assertThat(post(a.residentToken(), url + "/publish", null).status()).isEqualTo(403);
        assertThat(get(a.residentToken(), "/api/notices/all").status()).isEqualTo(403);
    }

    // ---------- voting ----------

    @Test
    void eachMemberVotesOnce() throws Exception {
        String id = openProposal(50, 51);
        assertThat(notificationCount(a.resident())).isEqualTo(1);
        assertThat(vote(a.residentToken(), id, "FOR").status()).isEqualTo(201);
        assertThat(vote(a.residentToken(), id, "AGAINST").status()).isEqualTo(409);

        Result detail = get(a.residentToken(), "/api/proposals/" + id);
        assertThat(detail.data().get("myVote").asText()).isEqualTo("FOR");
        assertThat(detail.data().get("counts").isNull()).isTrue();
        assertThat(vote(b.residentToken(), id, "FOR").status()).isEqualTo(404);
    }

    @Test
    void twoVotesAtTheSameTimeCountOnce() throws Exception {
        String id = openProposal(50, 51);
        Callable<Result> vote = () -> vote(a.residentToken(), id, "FOR");
        assertThat(together(vote, vote)).containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void votingFollowsTheTimes() throws Exception {
        String draft = proposal(50, 51);
        assertThat(get(a.residentToken(), "/api/proposals/" + draft).status()).isEqualTo(404);
        assertThat(get(a.residentToken(), "/api/proposals").items()).isEmpty();
        assertThat(get(a.adminToken(), "/api/proposals").items()).hasSize(1);
        assertThat(vote(a.adminToken(), draft, "FOR").status()).isEqualTo(409);

        LocalDateTime now = LocalDateTime.now();
        String open = "/api/proposals/" + draft + "/open-voting";
        assertThat(post(a.adminToken(), open, Map.of("endsAt", now.minusDays(1).toString())).status()).isEqualTo(400);
        assertThat(post(a.adminToken(), open, Map.of("startsAt", now.plusDays(2).toString(), "endsAt",
                now.plusDays(1).toString())).status()).isEqualTo(400);
        assertThat(post(a.adminToken(), open, Map.of("startsAt", now.plusDays(1).toString(), "endsAt",
                now.plusDays(2).toString())).status()).isEqualTo(200);
        assertThat(vote(a.adminToken(), draft, "FOR").status()).isEqualTo(409);
        assertThat(put(a.adminToken(), "/api/proposals/" + draft, proposalBody(1, 1)).status()).isEqualTo(409);

        String ended = openProposal(50, 51);
        endVoting();
        assertThat(vote(a.adminToken(), ended, "FOR").status()).isEqualTo(409);
    }

    // 3 active members in the society

    @Test
    void approvedWhenQuorumAndApprovalAreReached() throws Exception {
        assertThat(result(66, 100, "FOR", "ABSTAIN")).isEqualTo("APPROVED"); // 2 of 3 = 66.67% voted, 1 of 1 FOR
    }

    @Test
    void rejectedWhenQuorumIsMissed() throws Exception {
        assertThat(result(67, 51, "FOR", "FOR")).isEqualTo("REJECTED"); // 66.67% is less than 67%
    }

    @Test
    void approvalPercentDecides() throws Exception {
        assertThat(result(50, 50, "FOR", "AGAINST")).isEqualTo("APPROVED");
        assertThat(result(50, 51, "FOR", "AGAINST")).isEqualTo("REJECTED");
    }

    @Test
    void rejectedWithoutForOrAgainstVotes() throws Exception {
        assertThat(result(50, 1, "ABSTAIN", "ABSTAIN", "ABSTAIN")).isEqualTo("REJECTED");
        assertThat(result(1, 1)).isEqualTo("REJECTED");
    }

    private String result(int quorum, int approval, String... choices) throws Exception {
        String id = openProposal(quorum, approval);
        String[] tokens = {a.adminToken(), a.committeeToken(), a.residentToken()};
        for (int i = 0; i < choices.length; i++) {
            assertThat(vote(tokens[i], id, choices[i]).status()).isEqualTo(201);
        }
        votingScheduler.decideEndedVotings();
        assertThat(status(id)).isEqualTo("VOTING_OPEN");
        endVoting();
        votingScheduler.decideEndedVotings();
        assertThat(get(a.residentToken(), "/api/proposals/" + id).data().get("counts").isNull()).isFalse();
        return status(id);
    }

    private String status(String id) throws Exception {
        return get(a.residentToken(), "/api/proposals/" + id).data().at("/proposal/status").asText();
    }

    private void endVoting() {
        jdbc.update("UPDATE proposals SET voting_starts_at = ?, voting_ends_at = ? WHERE status = 'VOTING_OPEN'",
                LocalDateTime.now().minusDays(1), LocalDateTime.now().minusSeconds(1));
    }

    private Map<String, Object> proposalBody(int quorum, int approval) {
        return Map.of("title", "New gate", "description", "Build a gate", "estimatedCost", "5000",
                "quorumPercent", quorum, "approvalPercent", approval);
    }

    private String proposal(int quorum, int approval) throws Exception {
        return post(a.committeeToken(), "/api/proposals", proposalBody(quorum, approval)).id();
    }

    private String openProposal(int quorum, int approval) throws Exception {
        String id = proposal(quorum, approval);
        assertThat(post(a.committeeToken(), "/api/proposals/" + id + "/open-voting",
                Map.of("endsAt", LocalDateTime.now().plusDays(1).toString())).status()).isEqualTo(200);
        return id;
    }

    private Result vote(String token, String id, String choice) throws Exception {
        return post(token, "/api/proposals/" + id + "/votes", Map.of("choice", choice));
    }

    private String notice(String title) throws Exception {
        return post(a.committeeToken(), "/api/notices", Map.of("title", title, "body", "Text", "category", "GENERAL")).id();
    }
}
