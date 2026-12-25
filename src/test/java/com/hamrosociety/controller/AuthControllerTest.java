package com.hamrosociety.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hamrosociety.config.DefaultAdminConfig;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.PlatformRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.enums.SocietyType;
import com.hamrosociety.enums.UserStatus;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.model.EmailCode;
import com.hamrosociety.model.Society;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.EmailCodeRepository;
import com.hamrosociety.repository.RefreshTokenRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.service.Interface.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Real HTTP requests on the full app. Only the email sending is fake. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    private static final String ADMIN_EMAIL = "admin@test.com";
    private static final String PHONE = "9811111111";
    private static final String EMAIL = "ram@test.com";
    private static final String PASSWORD = "ram-password-1";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository users;
    @Autowired SocietyRepository societies;
    @Autowired SocietyMemberRepository members;
    @Autowired EmailCodeRepository codes;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired DefaultAdminConfig defaultAdminConfig;
    @MockitoBean EmailService emailService;

    private User admin;
    private Society societyA;

    private record Result(int status, JsonNode body) {
        JsonNode data() {
            return body.get("data");
        }

        String message() {
            return body.get("message").asText();
        }
    }

    @BeforeEach
    void cleanDatabase() {
        refreshTokens.deleteAll();
        codes.deleteAll();
        members.deleteAll();
        societies.deleteAll();
        admin = users.findByEmail(ADMIN_EMAIL).orElseThrow();
        users.findAll().stream().filter(u -> !u.getId().equals(admin.getId())).forEach(users::delete);
        societyA = society("Society A", SocietyStatus.ACTIVE);
    }

    // ---------- 1. admin login ----------

    @Test
    void adminLogsInWithEmailAndPassword() throws Exception {
        Result result = login("ADMIN@test.com", "admin-pass-123");

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.data().at("/user/platformRole").asText()).isEqualTo("DEVELOPER");
        assertThat(result.data().get("societies")).isEmpty();
        assertThat(result.body().toString()).doesNotContain("passwordHash").doesNotContain(admin.getPasswordHash());
        assertThat(me(result.data().get("accessToken").asText()).status()).isEqualTo(200);
    }

    @Test
    void restartNeverResetsTheAdmin() {
        assertThat(admin.getPhone()).isEqualTo("9800000000");
        long before = users.count();

        defaultAdminConfig.run();

        assertThat(users.count()).isEqualTo(before);
        assertThat(users.findByEmail(ADMIN_EMAIL).orElseThrow().getPasswordHash()).isEqualTo(admin.getPasswordHash());
    }

    // ---------- 2. first login ----------

    @Test
    void firstLoginCreatesUserAndLinksMember() throws Exception {
        SocietyMember member = member(societyA, PHONE, EMAIL, MemberRole.COMMITTEE);

        Result check = call("check", Map.of("identifier", "+977-" + PHONE));
        assertThat(check.data().get("nextStep").asText()).isEqualTo("CREATE_PASSWORD");
        assertThat(check.data().get("maskedEmail").asText()).isEqualTo("r***@test.com");
        assertThat(login(PHONE, PASSWORD).status()).isEqualTo(400);

        Result result = setPassword(PHONE, requestCode(PHONE), PASSWORD);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.data().get("selectedSocietyId").asText()).isEqualTo(societyA.getId().toString());
        assertThat(result.data().at("/societies/0/role").asText()).isEqualTo("COMMITTEE");
        User user = users.findByPhone(PHONE).orElseThrow();
        assertThat(user.getPlatformRole()).isEqualTo(PlatformRole.USER);
        SocietyMember linked = members.findBySocietyIdAndUserId(societyA.getId(), user.getId()).orElseThrow();
        assertThat(linked.getId()).isEqualTo(member.getId());
        assertThat(linked.getRegistrationStatus()).isEqualTo(RegistrationStatus.ACTIVE);

        assertThat(call("check", Map.of("identifier", EMAIL)).data().get("nextStep").asText()).isEqualTo("ENTER_PASSWORD");
        assertThat(login(PHONE, PASSWORD).status()).isEqualTo(200);
        assertThat(login("RAM@test.com", PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void unknownPersonIsNotRegistered() throws Exception {
        Result result = call("check", Map.of("identifier", "9899999999"));
        assertThat(result.status()).isEqualTo(404);
        assertThat(result.message()).isEqualTo("You are not registered in any society");
    }

    @Test
    void memberOfInactiveSocietyIsNotRegistered() throws Exception {
        member(society("Pending", SocietyStatus.PENDING), PHONE, EMAIL, MemberRole.RESIDENT);
        assertThat(call("check", Map.of("identifier", PHONE)).status()).isEqualTo(404);
    }

    @Test
    void noCodeWhenSocietiesSavedDifferentEmails() throws Exception {
        member(societyA, PHONE, EMAIL, MemberRole.RESIDENT);
        member(society("Society B", SocietyStatus.ACTIVE), PHONE, "other@test.com", MemberRole.RESIDENT);

        assertThat(call("send-code", Map.of("identifier", PHONE)).status()).isEqualTo(409);
        verify(emailService, never()).sendPasswordCode(any(), any(), anyInt());
    }

    @Test
    void memberIsNotLinkedWhenOnlyPhoneMatches() throws Exception {
        registeredUser();
        Society other = society("Society B", SocietyStatus.ACTIVE);
        member(other, PHONE, "other@test.com", MemberRole.ADMIN);

        assertThat(login(PHONE, PASSWORD).data().get("societies")).hasSize(1);
        assertThat(members.findBySocietyId(other.getId()).getFirst().getUser()).isNull();
    }

    // ---------- 3. wrong password ----------

    @Test
    void wrongPasswordIsRejected() throws Exception {
        registeredUser();
        Result result = login(PHONE, "wrong-password");
        assertThat(result.status()).isEqualTo(401);
        assertThat(result.message()).isEqualTo("Wrong phone/email or password");
    }

    // ---------- 4. wrong code ----------

    @Test
    void wrongTriesStaySavedAndBlockTheCodeAfterFive() throws Exception {
        member(societyA, PHONE, EMAIL, MemberRole.RESIDENT);
        String code = requestCode(PHONE);
        String wrong = code.equals("000000") ? "111111" : "000000";

        for (int i = 1; i <= 5; i++) {
            assertThat(setPassword(PHONE, wrong, PASSWORD).status()).isEqualTo(400);
            assertThat(codes.findAll().getFirst().getAttempts()).isEqualTo(i);
        }

        assertThat(setPassword(PHONE, code, PASSWORD).message()).startsWith("Too many wrong tries");
        assertThat(users.existsByPhone(PHONE)).isFalse();
    }

    @Test
    void codeWorksOnlyOnceAndNotAfterItExpires() throws Exception {
        member(societyA, PHONE, EMAIL, MemberRole.RESIDENT);
        String code = requestCode(PHONE);
        assertThat(setPassword(PHONE, code, PASSWORD).status()).isEqualTo(200);
        assertThat(setPassword(PHONE, code, "another-pass-1").status()).isEqualTo(400);

        EmailCode expired = codes.findAll().getFirst();
        expired.setUsedAt(null);
        expired.setExpiresAt(expired.getCreatedAt().minusSeconds(1));
        codes.save(expired);
        assertThat(setPassword(PHONE, code, "another-pass-1").status()).isEqualTo(400);
        assertThat(login(PHONE, PASSWORD).status()).isEqualTo(200);
    }

    @Test
    void codeIsLimitedToOnePerMinute() throws Exception {
        member(societyA, PHONE, EMAIL, MemberRole.RESIDENT);
        requestCode(PHONE);
        assertThat(call("send-code", Map.of("identifier", EMAIL)).status()).isEqualTo(429);
    }

    @Test
    void failedEmailDoesNotUseUpTheLimit() throws Exception {
        member(societyA, PHONE, EMAIL, MemberRole.RESIDENT);
        doThrow(new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "down"))
                .when(emailService).sendPasswordCode(any(), any(), anyInt());
        assertThat(call("send-code", Map.of("identifier", PHONE)).status()).isEqualTo(503);
        assertThat(codes.count()).isZero();
    }

    // ---------- 5. refresh tokens ----------

    @Test
    void reusedRefreshTokenLogsOutAllDevices() throws Exception {
        registeredUser();
        String phoneToken = refreshTokenOf(login(PHONE, PASSWORD));
        String laptopToken = refreshTokenOf(login(PHONE, PASSWORD));

        Result refreshed = refresh(phoneToken);
        assertThat(refreshed.status()).isEqualTo(200);
        String newToken = refreshTokenOf(refreshed);
        assertThat(newToken).isNotEqualTo(phoneToken);
        assertThat(refreshTokens.findAll()).noneMatch(t -> t.getTokenHash().equals(newToken));

        assertThat(refresh(phoneToken).status()).isEqualTo(401);
        assertThat(refresh(newToken).status()).isEqualTo(401);
        assertThat(refresh(laptopToken).status()).isEqualTo(401);
    }

    @Test
    void newPasswordLogsOutOldDevices() throws Exception {
        registeredUser();
        String oldToken = refreshTokenOf(login(PHONE, PASSWORD));

        assertThat(setPassword(EMAIL, requestCode(EMAIL), "brand-new-pass").status()).isEqualTo(200);

        assertThat(refresh(oldToken).status()).isEqualTo(401);
        assertThat(login(PHONE, PASSWORD).status()).isEqualTo(401);
        assertThat(login(PHONE, "brand-new-pass").status()).isEqualTo(200);
    }

    @Test
    void logoutEndsOneDeviceAndLogoutAllEndsEveryDevice() throws Exception {
        registeredUser();
        String first = refreshTokenOf(login(PHONE, PASSWORD));
        Result second = login(PHONE, PASSWORD);

        assertThat(call("logout", Map.of("refreshToken", first)).status()).isEqualTo(200);
        assertThat(refresh(first).status()).isEqualTo(401);
        Result stillIn = refresh(refreshTokenOf(second));
        assertThat(stillIn.status()).isEqualTo(200);

        assertThat(send(post("/api/auth/logout-all"), stillIn.data().get("accessToken").asText(), null).status()).isEqualTo(200);
        assertThat(refresh(refreshTokenOf(stillIn)).status()).isEqualTo(401);
    }

    // ---------- 6. blocked user ----------

    @Test
    void blockedUserCannotDoAnything() throws Exception {
        User user = registeredUser();
        Result session = login(PHONE, PASSWORD);

        for (UserStatus status : new UserStatus[]{UserStatus.LOCKED, UserStatus.DISABLED}) {
            user = users.findById(user.getId()).orElseThrow();
            user.setStatus(status);
            users.save(user);
            assertThat(login(PHONE, PASSWORD).status()).isEqualTo(403);
            assertThat(call("send-code", Map.of("identifier", PHONE)).status()).isEqualTo(403);
            assertThat(me(session.data().get("accessToken").asText()).status()).isEqualTo(401);
        }
        assertThat(refresh(refreshTokenOf(session)).status()).isEqualTo(403);
    }

    // ---------- societies and security ----------

    @Test
    void userWithManySocietiesChoosesOnlyTheirOwn() throws Exception {
        registeredUser();
        Society societyB = society("Society B", SocietyStatus.ACTIVE);
        member(societyB, PHONE, EMAIL, MemberRole.ADMIN);
        Society notMine = society("Society C", SocietyStatus.ACTIVE);

        Result result = login(PHONE, PASSWORD);
        assertThat(result.data().get("selectedSocietyId").isNull()).isTrue();
        assertThat(result.data().get("societies")).hasSize(2);
        String token = result.data().get("accessToken").asText();

        assertThat(selectSociety(token, notMine).status()).isEqualTo(403);
        Result selected = selectSociety(token, societyB);
        assertThat(selected.data().at("/society/role").asText()).isEqualTo("ADMIN");
        assertThat(me(selected.data().get("accessToken").asText()).data().get("selectedSocietyId").asText())
                .isEqualTo(societyB.getId().toString());

        Result refreshed = call("refresh", Map.of("refreshToken", refreshTokenOf(result), "societyId", societyB.getId()));
        assertThat(refreshed.data().get("selectedSocietyId").asText()).isEqualTo(societyB.getId().toString());
    }

    @Test
    void errorsAreJsonAndPrivatePagesNeedAToken() throws Exception {
        assertThat(send(get("/api/auth/me"), null, null).status()).isEqualTo(401);
        assertThat(me("not-a-token").body().get("success").asBoolean()).isFalse();
        assertThat(send(get("/api/anything"), null, null).status()).isEqualTo(401);

        Result invalid = call("set-password", Map.of("identifier", PHONE, "code", "12", "newPassword", "short"));
        assertThat(invalid.status()).isEqualTo(400);
        assertThat(invalid.body().get("errors").has("code")).isTrue();
        assertThat(invalid.body().get("errors").has("newPassword")).isTrue();
        assertThat(mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void onlyTheFrontendOriginIsAllowed() throws Exception {
        assertThat(corsStatus("http://localhost:5173")).isEqualTo(200);
        assertThat(corsStatus("http://evil.example")).isEqualTo(403);
    }

    // ---------- helpers ----------

    private int corsStatus(String origin) throws Exception {
        return mockMvc.perform(options("/api/auth/login")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "POST")).andReturn().getResponse().getStatus();
    }

    private Society society(String name, SocietyStatus status) {
        Society society = new Society();
        society.setName(name);
        society.setSocietyType(SocietyType.values()[0]);
        society.setProvince("Bagmati");
        society.setDistrict("Kathmandu");
        society.setMunicipality("Kathmandu");
        society.setWardNo(1);
        society.setStatus(status);
        society.setRequestedBy(admin);
        return societies.save(society);
    }

    private SocietyMember member(Society society, String phone, String email, MemberRole role) {
        SocietyMember member = new SocietyMember();
        member.setSociety(society);
        member.setFullName("Ram Sharma");
        member.setPhone(phone);
        member.setEmail(email);
        member.setRole(role);
        return members.save(member);
    }

    /** A user who already has a password and belongs to Society A. */
    private User registeredUser() {
        User user = new User();
        user.setFullName("Ram Sharma");
        user.setPhone(PHONE);
        user.setEmail(EMAIL);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user = users.save(user);
        SocietyMember member = member(societyA, PHONE, EMAIL, MemberRole.RESIDENT);
        member.setUser(user);
        member.setRegistrationStatus(RegistrationStatus.ACTIVE);
        members.save(member);
        return user;
    }

    private String requestCode(String identifier) throws Exception {
        assertThat(call("send-code", Map.of("identifier", identifier)).status()).isEqualTo(200);
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendPasswordCode(eq(EMAIL), code.capture(), anyInt());
        return code.getValue();
    }

    private Result login(String identifier, String password) throws Exception {
        return call("login", Map.of("identifier", identifier, "password", password));
    }

    private Result setPassword(String identifier, String code, String password) throws Exception {
        return call("set-password", Map.of("identifier", identifier, "code", code, "newPassword", password));
    }

    private Result refresh(String token) throws Exception {
        return call("refresh", Map.of("refreshToken", token));
    }

    private Result selectSociety(String accessToken, Society society) throws Exception {
        return send(post("/api/auth/select-society"), accessToken, Map.of("societyId", society.getId()));
    }

    private Result me(String accessToken) throws Exception {
        return send(get("/api/auth/me"), accessToken, null);
    }

    private String refreshTokenOf(Result result) {
        return result.data().get("refreshToken").asText();
    }

    private Result call(String path, Map<String, ?> body) throws Exception {
        return send(post("/api/auth/" + path), null, body);
    }

    private Result send(MockHttpServletRequestBuilder request, String accessToken, Map<String, ?> body) throws Exception {
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        MockHttpServletResponse response = mockMvc.perform(request).andReturn().getResponse();
        return new Result(response.getStatus(), objectMapper.readTree(response.getContentAsString()));
    }
}
