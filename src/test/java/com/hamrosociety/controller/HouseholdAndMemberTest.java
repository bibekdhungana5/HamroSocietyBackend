package com.hamrosociety.controller;

import com.hamrosociety.ApiTestBase;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.SocietyMember;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HouseholdAndMemberTest extends ApiTestBase {

    private TestSociety a;
    private TestSociety b;

    @BeforeEach
    void setUp() {
        a = newSociety("A");
        b = newSociety("B");
    }

    @Test
    void adminManagesHouseholds() throws Exception {
        Result created = post(a.adminToken(), "/api/households", household("H-1"));
        assertThat(created.status()).isEqualTo(201);
        assertThat(post(a.adminToken(), "/api/households", household("H-1")).status()).isEqualTo(409);
        assertThat(post(b.adminToken(), "/api/households", household("H-1")).status()).isEqualTo(201);
        String url = "/api/households/" + created.id();

        Map<String, Object> update = new HashMap<>(household("H-2"));
        update.put("status", "ACTIVE");
        update.put("headMemberId", a.resident().getId());
        assertThat(put(a.adminToken(), url, update).status()).isEqualTo(400);

        Map<String, Object> resident = member(a.resident().getPhone(), a.resident().getEmail());
        resident.put("householdId", created.id());
        assertThat(put(a.adminToken(), "/api/members/" + a.resident().getId(), resident).status()).isEqualTo(200);
        assertThat(put(a.adminToken(), url, update).data().get("headMemberId").asText())
                .isEqualTo(a.resident().getId().toString());
        assertThat(delete(a.adminToken(), url).status()).isEqualTo(409);

        assertThat(delete(a.adminToken(), "/api/members/" + a.resident().getId()).status()).isEqualTo(200);
        assertThat(get(a.adminToken(), url).data().get("headMemberId").isNull()).isTrue();
        assertThat(delete(a.adminToken(), url).status()).isEqualTo(200);
        assertThat(get(a.adminToken(), url).status()).isEqualTo(404);
        assertThat(post(a.adminToken(), "/api/households", household("H-2")).id()).isEqualTo(created.id());
    }

    @Test
    void newMemberIsPreRegisteredAndCanBeAddedAgainAfterRemoval() throws Exception {
        Result added = post(a.adminToken(), "/api/members", member("+977 9841000001", "Gita@Test.com"));
        assertThat(added.status()).isEqualTo(201);
        assertThat(added.data().get("registrationStatus").asText()).isEqualTo("PRE_REGISTERED");
        assertThat(added.data().get("role").asText()).isEqualTo("RESIDENT");
        assertThat(added.data().get("phone").asText()).isEqualTo("9841000001");
        assertThat(added.data().get("email").asText()).isEqualTo("gita@test.com");

        assertThat(post(a.adminToken(), "/api/members", member("9841000001", "x@test.com")).status()).isEqualTo(409);
        assertThat(post(a.adminToken(), "/api/members", member("9841000002", "gita@test.com")).status()).isEqualTo(409);
        Map<String, Object> noEmail = member("9841000003", null);
        assertThat(post(a.adminToken(), "/api/members", noEmail).status()).isEqualTo(400);

        assertThat(delete(a.adminToken(), "/api/members/" + added.id()).status()).isEqualTo(200);
        assertThat(get(a.adminToken(), "/api/members/" + added.id()).status()).isEqualTo(404);
        assertThat(post(a.adminToken(), "/api/members", member("9841000001", "new@test.com")).id()).isEqualTo(added.id());
    }

    @Test
    void searchTreatsSpecialCharactersAsText() throws Exception {
        assertThat(get(a.committeeToken(), "/api/members?search=resident").items()).hasSize(1);
        assertThat(get(a.committeeToken(), "/api/members?search=" + a.admin().getPhone()).items()).hasSize(1);
        assertThat(get(a.committeeToken(), "/api/members?search=%25").items()).isEmpty();
        assertThat(get(a.committeeToken(), "/api/members?role=ADMIN&size=100000").items()).hasSize(1);
        newHousehold(a.society(), "H-7");
        assertThat(get(a.committeeToken(), "/api/households?search=h-7&status=ACTIVE").items()).hasSize(1);
        assertThat(get(a.committeeToken(), "/api/households?status=INACTIVE").items()).isEmpty();
    }

    @Test
    void phoneIsFixedAfterTheMemberHasLoggedIn() throws Exception {
        String url = "/api/members/" + a.resident().getId();
        assertThat(put(a.adminToken(), url, member("9841000009", a.resident().getEmail())).status()).isEqualTo(409);
        assertThat(put(a.adminToken(), url, member(a.resident().getPhone(), a.resident().getEmail())).status()).isEqualTo(200);
    }

    @Test
    void lastAdminIsProtected() throws Exception {
        String url = "/api/members/" + a.admin().getId();
        assertThat(delete(a.adminToken(), url).status()).isEqualTo(409);
        assertThat(patch(a.adminToken(), url + "/role", Map.of("role", "RESIDENT")).status()).isEqualTo(409);

        // An admin who never logged in does not count
        String preRegistered = post(a.adminToken(), "/api/members", member("9841000001", "p@test.com")).id();
        assertThat(patch(a.adminToken(), "/api/members/" + preRegistered + "/role", Map.of("role", "ADMIN")).status()).isEqualTo(200);
        assertThat(delete(a.adminToken(), url).status()).isEqualTo(409);

        Result promoted = patch(a.adminToken(), "/api/members/" + a.committee().getId() + "/role",
                Map.of("role", "ADMIN", "committeePosition", "Chairperson"));
        assertThat(promoted.data().get("committeePosition").asText()).isEqualTo("Chairperson");
        assertThat(delete(a.adminToken(), url).status()).isEqualTo(200);
        assertThat(get(a.adminToken(), "/api/members").status()).isEqualTo(403);
    }

    @Test
    void twoAdminsCannotRemoveEachOtherAtTheSameTime() throws Exception {
        SocietyMember second = newMember(a.society(), MemberRole.ADMIN);
        String secondToken = token(second);
        together(() -> delete(a.adminToken(), "/api/members/" + second.getId()),
                () -> delete(secondToken, "/api/members/" + a.admin().getId()));
        assertThat(members.countActiveAdmins(a.society().getId())).isEqualTo(1);
    }

    @Test
    void residentSeesOnlyPublicDetailsAndCannotChangeAnything() throws Exception {
        newHousehold(a.society(), "H-1", a.committee());
        Result directory = get(a.residentToken(), "/api/members/directory");
        assertThat(directory.items()).hasSize(3);
        List<String> fields = new ArrayList<>();
        directory.items().get(0).fieldNames().forEachRemaining(fields::add);
        assertThat(fields).containsExactlyInAnyOrder("id", "fullName", "role", "committeePosition", "householdNo");

        String self = "/api/members/" + a.resident().getId();
        assertThat(get(a.residentToken(), "/api/members").status()).isEqualTo(403);
        assertThat(get(a.residentToken(), "/api/members/" + a.admin().getId()).status()).isEqualTo(403);
        assertThat(get(a.residentToken(), "/api/households").status()).isEqualTo(403);
        for (String token : List.of(a.residentToken(), a.committeeToken())) {
            assertThat(patch(token, self + "/role", Map.of("role", "ADMIN")).status()).isEqualTo(403);
            assertThat(post(token, "/api/members", member("9841000001", "x@test.com")).status()).isEqualTo(403);
            assertThat(delete(token, self).status()).isEqualTo(403);
            assertThat(post(token, "/api/households", household("H-9")).status()).isEqualTo(403);
        }
    }

    @Test
    void anotherSocietysDataIsNotFound() throws Exception {
        Household other = newHousehold(b.society(), "B-1");
        String memberUrl = "/api/members/" + b.resident().getId();
        assertThat(get(a.adminToken(), memberUrl).status()).isEqualTo(404);
        assertThat(delete(a.adminToken(), memberUrl).status()).isEqualTo(404);
        assertThat(patch(a.adminToken(), memberUrl + "/role", Map.of("role", "ADMIN")).status()).isEqualTo(404);
        assertThat(get(a.adminToken(), "/api/households/" + other.getId()).status()).isEqualTo(404);
        Map<String, Object> request = member("9841000001", "x@test.com");
        request.put("householdId", other.getId());
        assertThat(post(a.adminToken(), "/api/members", request).status()).isEqualTo(404);
        assertThat(get(a.adminToken(), "/api/members").data().get("totalItems").asInt()).isEqualTo(3);
    }

    private Map<String, Object> household(String number) {
        return Map.of("householdNo", number, "ownershipType", "OWNER");
    }

    private Map<String, Object> member(String phone, String email) {
        Map<String, Object> member = new HashMap<>();
        member.put("fullName", "Gita Thapa");
        member.put("phone", phone);
        member.put("email", email);
        return member;
    }
}
