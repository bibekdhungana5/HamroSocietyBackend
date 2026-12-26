package com.hamrosociety.controller;

import com.hamrosociety.ApiTestBase;
import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

class SocietyRegistrationTest extends ApiTestBase {

    private static final String PHONE = "9811111111";
    private static final String EMAIL = "sita@test.com";
    private static final String PASSWORD = "sita-pass-1";
    private static final byte[] PDF = "%PDF-1.4\nhello\n%%EOF\n".getBytes();

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Test
    void approvedApplicantBecomesAdmin() throws Exception {
        Result created = register(sendCode(), PDF);
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.data().get("status").asText()).isEqualTo("PENDING");
        String url = "/api/developer/societies/" + created.id();

        // PENDING: can log in, but there is no society to use
        Result pending = login();
        assertThat(pending.data().get("societies")).isEmpty();
        String pendingToken = pending.data().get("accessToken").asText();
        assertThat(get(pendingToken, "/api/notifications").status()).isEqualTo(403);
        assertThat(get(pendingToken, "/api/society-registrations/mine").data()).hasSize(1);
        assertThat(get(pendingToken, url).status()).isEqualTo(403);

        assertThat(get(developerToken(), "/api/developer/societies?status=PENDING").items()).hasSize(1);
        assertThat(get(developerToken(), "/api/developer/societies?status=ACTIVE").items()).isEmpty();
        byte[] file = mockMvc.perform(request(org.springframework.http.HttpMethod.GET, url + "/document")
                .header("Authorization", "Bearer " + developerToken())).andReturn().getResponse().getContentAsByteArray();
        assertThat(file).isEqualTo(PDF);

        assertThat(post(developerToken(), url + "/approve", null).status()).isEqualTo(200);
        verify(emailService).sendSocietyApproved(eq(EMAIL), any(), eq("New Society"));
        Result active = login();
        assertThat(active.data().at("/societies/0/role").asText()).isEqualTo("ADMIN");
        assertThat(get(active.data().get("accessToken").asText(), "/api/notifications").status()).isEqualTo(200);

        assertThat(post(developerToken(), url + "/approve", null).status()).isEqualTo(409);
    }

    @Test
    void developerCanChangeTheDecisionLater() throws Exception {
        String url = "/api/developer/societies/" + register(sendCode(), PDF).id();
        assertThat(post(developerToken(), url + "/reject", Map.of("reason", "x")).status()).isEqualTo(200);
        assertThat(post(developerToken(), url + "/reject", Map.of("reason", "x")).status()).isEqualTo(409);
        assertThat(post(developerToken(), url + "/approve", null).status()).isEqualTo(200);
        String adminToken = login().data().get("accessToken").asText();
        assertThat(get(adminToken, "/api/notifications").status()).isEqualTo(200);

        // Rejected after approval: the members are locked out, also with a token they already have
        assertThat(post(developerToken(), url + "/reject", Map.of("reason", "Fake papers")).status()).isEqualTo(200);
        assertThat(get(adminToken, "/api/notifications").status()).isNotEqualTo(200);
        assertThat(login().data().get("societies")).isEmpty();

        // Approved again: the same admin comes back, not a second one
        assertThat(post(developerToken(), url + "/approve", null).status()).isEqualTo(200);
        assertThat(login().data().at("/societies/0/role").asText()).isEqualTo("ADMIN");
        assertThat(members.count()).isEqualTo(1);
    }

    @Test
    void deletedSocietyIsHiddenFromEveryone() throws Exception {
        String id = register(sendCode(), PDF).id();
        String url = "/api/developer/societies/" + id;
        post(developerToken(), url + "/approve", null);
        String token = login().data().get("accessToken").asText();
        assertThat(delete(token, url).status()).isEqualTo(403);
        assertThat(delete(developerToken(), url).status()).isEqualTo(200);

        assertThat(get(developerToken(), url).status()).isEqualTo(404);
        assertThat(delete(developerToken(), url).status()).isEqualTo(404);
        assertThat(post(developerToken(), url + "/approve", null).status()).isEqualTo(404);
        assertThat(get(developerToken(), "/api/developer/societies").items()).isEmpty();
        assertThat(get(token, "/api/notifications").status()).isNotEqualTo(200);
        Result login = login();
        assertThat(login.data().get("societies")).isEmpty();
        String newToken = login.data().get("accessToken").asText();
        assertThat(get(newToken, "/api/society-registrations/mine").data()).isEmpty();
        assertThat(applyAgain(newToken).status()).isEqualTo(201);
        assertThat(societies.existsById(UUID.fromString(id))).isTrue(); // the data is kept
    }

    @Test
    void rejectedRequestCanBeSentAgain() throws Exception {
        String id = register(sendCode(), PDF).id();
        String token = login().data().get("accessToken").asText();
        assertThat(resubmit(token, id, null).status()).isEqualTo(409); // still PENDING
        post(developerToken(), "/api/developer/societies/" + id + "/reject", Map.of("reason", "Wrong ward"));

        TestSociety other = newSociety("Other");
        assertThat(resubmit(other.adminToken(), id, null).status()).isEqualTo(404);
        assertThat(resubmit(token, id, "not a pdf".getBytes()).status()).isEqualTo(400);

        Result again = resubmit(token, id, null);
        assertThat(again.status()).isEqualTo(200);
        assertThat(again.id()).isEqualTo(id);
        assertThat(again.data().get("status").asText()).isEqualTo("PENDING");
        assertThat(again.data().get("name").asText()).isEqualTo("Fixed Name");
        assertThat(again.data().get("wardNo").asInt()).isEqualTo(7);
        assertThat(again.data().get("reviewRemarks").isNull()).isTrue();
        assertThat(resubmit(token, id, null).status()).isEqualTo(409);

        // Without a new PDF the old one is still there
        byte[] file = mockMvc.perform(request(org.springframework.http.HttpMethod.GET,
                "/api/developer/societies/" + id + "/document").header("Authorization", "Bearer " + developerToken()))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(file).isEqualTo(PDF);
        assertThat(post(developerToken(), "/api/developer/societies/" + id + "/approve", null).status()).isEqualTo(200);
    }

    @Test
    void rejectedApplicantCanApplyAgain() throws Exception {
        String id = register(sendCode(), PDF).id();
        String url = "/api/developer/societies/" + id + "/reject";
        assertThat(post(developerToken(), url, Map.of("reason", " ")).status()).isEqualTo(400);
        assertThat(post(developerToken(), url, Map.of("reason", "PDF is not clear")).status()).isEqualTo(200);
        verify(emailService).sendSocietyRejected(eq(EMAIL), any(), eq("New Society"), eq("PDF is not clear"));

        Result login = login();
        assertThat(login.data().get("societies")).isEmpty();
        String token = login.data().get("accessToken").asText();
        assertThat(applyAgain(token).status()).isEqualTo(201);
        assertThat(applyAgain(token).status()).isEqualTo(409);
    }

    @Test
    void failedReviewEmailKeepsTheDecision() throws Exception {
        String id = register(sendCode(), PDF).id();
        doThrow(ApiException.conflict("mail down")).when(emailService).sendSocietyApproved(any(), any(), any());
        assertThat(post(developerToken(), "/api/developer/societies/" + id + "/approve", null).status()).isEqualTo(200);
        assertThat(societies.findById(UUID.fromString(id)).orElseThrow().getStatus()).isEqualTo(SocietyStatus.ACTIVE);
    }

    @Test
    void onlyARealPdfIsAcceptedAndTheCodeIsNotLost() throws Exception {
        String code = sendCode();
        assertThat(register(code, null).status()).isEqualTo(400);
        assertThat(register(code, "MZ this is an exe".getBytes()).status()).isEqualTo(400);
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PDF, 0, big, 0, 9);
        assertThat(register(code, big).status()).isEqualTo(400);
        assertThat(users.existsByPhone(PHONE)).isFalse();
        assertThat(register(code, PDF).status()).isEqualTo(201);
    }

    @Test
    void wrongCodeSavesNothing() throws Exception {
        String code = sendCode();
        String wrong = code.equals("000000") ? "111111" : "000000";
        long filesBefore = fileCount();
        assertThat(register(wrong, PDF).status()).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT attempts FROM email_codes", Integer.class)).isEqualTo(1);
        assertThat(users.existsByPhone(PHONE)).isFalse();
        assertThat(fileCount()).isEqualTo(filesBefore);
    }

    @Test
    void existingAccountMustLogIn() throws Exception {
        TestSociety a = newSociety("A");
        Result result = post(null, "/api/society-registrations/send-code",
                Map.of("phone", a.resident().getPhone(), "email", EMAIL));
        assertThat(result.status()).isEqualTo(409);
        verify(emailService, never()).sendPasswordCode(any(), any(), anyInt());
    }

    @Test
    void wrongFieldsGiveClearErrors() throws Exception {
        Result result = perform(multipart("/api/society-registrations").file(new MockMultipartFile("document", PDF))
                .param("society.wardNo", "abc").param("society.societyType", "CASTLE").param("phone", PHONE), null);
        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().get("errors").toString()).doesNotContain("Failed to convert").doesNotContain("java.");
        assertThat(get(null, "/api/developer/societies").status()).isEqualTo(401);
        assertThat(get(developerToken(), "/api/developer/societies/not-an-id").status()).isEqualTo(400);
        assertThat(get(developerToken(), "/api/developer/societies?status=NOPE").status()).isEqualTo(400);
    }

    private String sendCode() throws Exception {
        assertThat(post(null, "/api/society-registrations/send-code", Map.of("phone", "+977" + PHONE, "email", EMAIL)).status())
                .isEqualTo(200);
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordCode(eq(EMAIL), code.capture(), anyInt());
        return code.getValue();
    }

    private Result register(String code, byte[] pdf) throws Exception {
        var builder = multipart("/api/society-registrations");
        if (pdf != null) {
            builder.file(new MockMultipartFile("document", "any.pdf", "application/pdf", pdf));
        }
        return perform(builder.param("society.name", "New Society").param("society.societyType", "RESIDENTIAL_SOCIETY")
                .param("society.province", "Bagmati").param("society.district", "Lalitpur")
                .param("society.municipality", "Lalitpur").param("society.wardNo", "5")
                .param("society.establishedOn", "2020-01-15")
                .param("fullName", "Sita Rai").param("phone", PHONE).param("email", EMAIL)
                .param("code", code).param("password", PASSWORD), null);
    }

    private Result applyAgain(String token) throws Exception {
        return perform(multipart("/api/society-registrations/mine").file(new MockMultipartFile("document", PDF))
                .param("name", "Second Try").param("societyType", "RESIDENTIAL_SOCIETY").param("province", "Bagmati")
                .param("district", "Lalitpur").param("municipality", "Lalitpur").param("wardNo", "5"), token);
    }

    private Result resubmit(String token, String id, byte[] pdf) throws Exception {
        var builder = multipart("/api/society-registrations/mine/" + id + "/resubmit");
        if (pdf != null) {
            builder.file(new MockMultipartFile("document", pdf));
        }
        return perform(builder.param("name", "Fixed Name").param("societyType", "RESIDENTIAL_SOCIETY")
                .param("province", "Bagmati").param("district", "Lalitpur").param("municipality", "Lalitpur")
                .param("wardNo", "7"), token);
    }

    private Result login() throws Exception {
        Result result = post(null, "/api/auth/login", Map.of("identifier", PHONE, "password", PASSWORD));
        assertThat(result.status()).isEqualTo(200);
        return result;
    }

    private long fileCount() throws IOException {
        Path dir = Path.of(uploadDir);
        if (!Files.exists(dir)) {
            return 0;
        }
        try (var files = Files.list(dir)) {
            return files.count();
        }
    }
}
