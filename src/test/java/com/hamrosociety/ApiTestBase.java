package com.hamrosociety;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.enums.SocietyType;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.Society;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.HouseholdRepository;
import com.hamrosociety.repository.NotificationRepository;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.security.CustomUserDetails;
import com.hamrosociety.security.JwtService;
import com.hamrosociety.service.Interface.EmailService;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Shared helpers: a clean database, ready-made societies and real HTTP requests. Only email is fake. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestBase {

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected JwtService jwtService;
    @Autowired protected UserRepository users;
    @Autowired protected SocietyRepository societies;
    @Autowired protected SocietyMemberRepository members;
    @Autowired protected HouseholdRepository households;
    @Autowired protected NotificationRepository notifications;
    @MockitoBean protected EmailService emailService;

    private int nextPhone;

    /** One society with one member of each role. The strings are access tokens. */
    protected record TestSociety(Society society, SocietyMember admin, SocietyMember committee, SocietyMember resident,
                                 String adminToken, String committeeToken, String residentToken) {
    }

    protected record Result(int status, JsonNode body) {
        public JsonNode data() {
            return body.get("data");
        }

        public String id() {
            return data().get("id").asText();
        }

        public JsonNode items() {
            return data().get("items");
        }
    }

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        nextPhone = 0;
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema = 'PUBLIC'", String.class)
                .forEach(table -> jdbc.execute("DELETE FROM \"" + table + "\""
                        + (table.equalsIgnoreCase("users") ? " WHERE platform_role <> 'DEVELOPER'" : "")));
        jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");
    }

    protected User developer() {
        return users.findByEmail("admin@test.com").orElseThrow();
    }

    protected String developerToken() {
        return jwtService.createAccessToken(new CustomUserDetails(developer(), null));
    }

    protected TestSociety newSociety(String name) {
        Society society = new Society();
        society.setName(name);
        society.setSocietyType(SocietyType.RESIDENTIAL_SOCIETY);
        society.setProvince("Bagmati");
        society.setDistrict("Kathmandu");
        society.setMunicipality("Kathmandu");
        society.setWardNo(1);
        society.setStatus(SocietyStatus.ACTIVE);
        society.setRequestedBy(developer());
        society = societies.save(society);

        SocietyMember admin = newMember(society, MemberRole.ADMIN);
        SocietyMember committee = newMember(society, MemberRole.COMMITTEE);
        SocietyMember resident = newMember(society, MemberRole.RESIDENT);
        return new TestSociety(society, admin, committee, resident, token(admin), token(committee), token(resident));
    }

    /** An ACTIVE member who has already logged in. */
    protected SocietyMember newMember(Society society, MemberRole role) {
        String phone = "98200%05d".formatted(nextPhone++);
        User user = new User();
        user.setFullName(role + " " + phone);
        user.setPhone(phone);
        user.setEmail(phone + "@test.com");
        user.setPasswordHash("not-used");
        user = users.save(user);

        SocietyMember member = new SocietyMember();
        member.setSociety(society);
        member.setUser(user);
        member.setFullName(user.getFullName());
        member.setPhone(phone);
        member.setEmail(user.getEmail());
        member.setRole(role);
        member.setRegistrationStatus(RegistrationStatus.ACTIVE);
        return members.save(member);
    }

    protected String token(SocietyMember member) {
        return jwtService.createAccessToken(new CustomUserDetails(member.getUser(), member));
    }

    protected Household newHousehold(Society society, String householdNo, SocietyMember... people) {
        Household household = new Household();
        household.setSociety(society);
        household.setHouseholdNo(householdNo);
        household = households.save(household);
        for (SocietyMember person : people) {
            person.setHousehold(household);
            members.save(person);
        }
        return household;
    }

    protected long notificationCount(SocietyMember member) {
        return notifications.countByMemberIdAndIsReadFalse(member.getId());
    }

    protected Result get(String token, String path) throws Exception {
        return send("GET", token, path, null);
    }

    protected Result post(String token, String path, Object body) throws Exception {
        return send("POST", token, path, body);
    }

    protected Result put(String token, String path, Object body) throws Exception {
        return send("PUT", token, path, body);
    }

    protected Result patch(String token, String path, Object body) throws Exception {
        return send("PATCH", token, path, body);
    }

    protected Result delete(String token, String path) throws Exception {
        return send("DELETE", token, path, null);
    }

    private Result send(String method, String token, String path, Object body) throws Exception {
        MockHttpServletRequestBuilder builder =
                request(org.springframework.http.HttpMethod.valueOf(method), java.net.URI.create(path));
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        }
        return perform(builder, token);
    }

    protected Result perform(MockHttpServletRequestBuilder builder, String token) throws Exception {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        MockHttpServletResponse response = mockMvc.perform(builder).andReturn().getResponse();
        String text = response.getContentAsString(StandardCharsets.UTF_8);
        return new Result(response.getStatus(), text.startsWith("{") ? objectMapper.readTree(text) : null);
    }

    /** Runs both requests at the same moment and returns their HTTP statuses. */
    protected List<Integer> together(Callable<Result> first, Callable<Result> second) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (Callable<Result> call : List.of(first, second)) {
                results.add(pool.submit(() -> {
                    start.await();
                    return call.call().status();
                }));
            }
            start.countDown();
            return List.of(results.get(0).get(), results.get(1).get());
        }
    }
}
