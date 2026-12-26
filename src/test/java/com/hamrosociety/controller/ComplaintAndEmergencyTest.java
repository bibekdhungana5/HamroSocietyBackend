package com.hamrosociety.controller;

import com.hamrosociety.ApiTestBase;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.model.SocietyMember;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ComplaintAndEmergencyTest extends ApiTestBase {

    private TestSociety a;
    private TestSociety b;

    @BeforeEach
    void setUp() {
        a = newSociety("A");
        b = newSociety("B");
    }

    @Test
    void complaintGoesThroughAllSteps() throws Exception {
        String id = complaint();
        assertThat(changeStatus(id, "RESOLVED", "Done").status()).isEqualTo(409);
        assertThat(changeStatus(id, "IN_PROGRESS", null).status()).isEqualTo(200);
        assertThat(changeStatus(id, "RESOLVED", " ").status()).isEqualTo(400);
        assertThat(changeStatus(id, "RESOLVED", "Fixed the pipe").data().get("resolvedAt").isNull()).isFalse();
        assertThat(changeStatus(id, "REJECTED", "No").status()).isEqualTo(409);
        assertThat(changeStatus(id, "CLOSED", null).status()).isEqualTo(200);
        assertThat(changeStatus(id, "OPEN", null).status()).isEqualTo(409);
        assertThat(notificationCount(a.resident())).isEqualTo(3);
    }

    @Test
    void rejectingNeedsANote() throws Exception {
        String id = complaint();
        assertThat(changeStatus(id, "REJECTED", null).status()).isEqualTo(400);
        assertThat(changeStatus(id, "REJECTED", "Not our area").status()).isEqualTo(200);
        assertThat(assign(id, a.committee()).status()).isEqualTo(409);
    }

    @Test
    void assignOnlyToAdminOrCommitteeOfThisSociety() throws Exception {
        String id = complaint();
        assertThat(assign(id, a.committee()).data().get("assignedTo").asText()).isEqualTo(a.committee().getFullName());
        assertThat(assign(id, a.resident()).status()).isEqualTo(400);
        assertThat(assign(id, b.committee()).status()).isEqualTo(404);
    }

    @Test
    void complaintsArePrivate() throws Exception {
        String id = complaint();
        String neighbour = token(newMember(a.society(), MemberRole.RESIDENT));
        assertThat(get(a.residentToken(), "/api/complaints/mine").items()).hasSize(1);
        assertThat(get(a.residentToken(), "/api/complaints/" + id).status()).isEqualTo(200);
        assertThat(get(neighbour, "/api/complaints/mine").items()).isEmpty();
        assertThat(get(neighbour, "/api/complaints/" + id).status()).isEqualTo(404);
        assertThat(get(b.adminToken(), "/api/complaints/" + id).status()).isEqualTo(404);
        assertThat(get(b.adminToken(), "/api/complaints").items()).isEmpty();
        assertThat(get(a.committeeToken(), "/api/complaints?status=OPEN").items()).hasSize(1);
        assertThat(get(a.residentToken(), "/api/complaints").status()).isEqualTo(403);
        assertThat(patch(a.residentToken(), "/api/complaints/" + id + "/status", Map.of("status", "IN_PROGRESS")).status())
                .isEqualTo(403);
    }

    @Test
    void alertReachesAllMembersUntilResolved() throws Exception {
        Map<String, Object> alert = Map.of("alertType", "FIRE", "severity", "CRITICAL",
                "title", "x".repeat(200), "message", "Leave the building");
        assertThat(post(a.residentToken(), "/api/emergency-alerts", alert).status()).isEqualTo(403);
        Result sent = post(a.committeeToken(), "/api/emergency-alerts", alert);
        assertThat(sent.status()).isEqualTo(201);
        assertThat(get(a.residentToken(), "/api/emergency-alerts/active").data()).hasSize(1);
        assertThat(get(b.residentToken(), "/api/emergency-alerts/active").data()).isEmpty();
        assertThat(notificationCount(a.resident())).isEqualTo(1);

        String resolve = "/api/emergency-alerts/" + sent.id() + "/resolve";
        assertThat(post(b.adminToken(), resolve, null).status()).isEqualTo(404);
        assertThat(post(a.adminToken(), resolve, null).status()).isEqualTo(200);
        assertThat(post(a.adminToken(), resolve, null).status()).isEqualTo(409);
        assertThat(get(a.residentToken(), "/api/emergency-alerts/active").data()).isEmpty();
        assertThat(get(a.adminToken(), "/api/emergency-alerts").items()).hasSize(1);
    }

    @Test
    void complaintAndAlertCanHaveALocation() throws Exception {
        Map<String, Object> place = Map.of("lat", 27.7, "lng", 85.3, "name", "Temple");
        Map<String, Object> complaint = new HashMap<>(Map.of("category", "WATER", "title", "Leak", "description", "Big"));
        complaint.put("location", place);
        String id = post(a.residentToken(), "/api/complaints", complaint).id();
        Result saved = get(a.adminToken(), "/api/complaints/" + id);
        assertThat(saved.data().at("/location/lat").asDouble()).isEqualTo(27.7);
        assertThat(saved.data().at("/location/name").asText()).isEqualTo("Temple");
        assertThat(get(a.adminToken(), "/api/complaints/" + complaint()).data().get("location").isNull()).isTrue();

        Map<String, Object> alert = new HashMap<>(Map.of("alertType", "FIRE", "severity", "CRITICAL",
                "title", "Fire", "message", "Help"));
        alert.put("location", Map.of("lat", 27.7, "lng", 85.3));
        assertThat(post(a.adminToken(), "/api/emergency-alerts", alert).status()).isEqualTo(201);
        var active = get(a.residentToken(), "/api/emergency-alerts/active").data().get(0);
        assertThat(active.at("/location/lng").asDouble()).isEqualTo(85.3);
        assertThat(active.at("/location/name").isNull()).isTrue();

        for (Map<String, Object> wrong : List.of(Map.<String, Object>of("lat", 27.7), Map.<String, Object>of("lat", 91, "lng", 85))) {
            alert.put("location", wrong);
            assertThat(post(a.adminToken(), "/api/emergency-alerts", alert).status()).isEqualTo(400);
        }
    }

    @Test
    void notificationsBelongToOneMember() throws Exception {
        changeStatus(complaint(), "IN_PROGRESS", null);
        Result list = get(a.residentToken(), "/api/notifications");
        assertThat(list.items()).hasSize(1);
        assertThat(list.items().get(0).get("refType").asText()).isEqualTo("COMPLAINT");
        String read = "/api/notifications/" + list.items().get(0).get("id").asText() + "/read";
        assertThat(patch(a.adminToken(), read, null).status()).isEqualTo(404);
        assertThat(get(a.residentToken(), "/api/notifications/unread-count").data().asInt()).isEqualTo(1);
        assertThat(patch(a.residentToken(), read, null).status()).isEqualTo(200);
        assertThat(get(a.residentToken(), "/api/notifications/unread-count").data().asInt()).isZero();

        changeStatus(complaint(), "IN_PROGRESS", null);
        assertThat(patch(a.residentToken(), "/api/notifications/read-all", null).status()).isEqualTo(200);
        assertThat(get(a.residentToken(), "/api/notifications/unread-count").data().asInt()).isZero();
    }

    private String complaint() throws Exception {
        Result result = post(a.residentToken(), "/api/complaints",
                Map.of("category", "WATER", "title", "No water", "description", "Since morning"));
        assertThat(result.status()).isEqualTo(201);
        assertThat(result.data().get("priority").asText()).isEqualTo("MEDIUM");
        return result.id();
    }

    private Result changeStatus(String id, String status, String note) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        body.put("resolutionNote", note);
        return patch(a.committeeToken(), "/api/complaints/" + id + "/status", body);
    }

    private Result assign(String id, SocietyMember member) throws Exception {
        return patch(a.adminToken(), "/api/complaints/" + id + "/assign", Map.of("memberId", member.getId()));
    }
}
