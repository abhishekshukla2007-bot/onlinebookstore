package com.bookstore.identity.controller;

import com.bookstore.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises authentication endpoints through the Spring MVC and persistence
 * stack.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** Verifies registration persists only a password hash and omits secrets. */
    @Test
    void shouldRegisterUserAndStoreHashedPassword()
            throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson("register@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email")
                        .value("register@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        var user = userRepository
                .findByEmail("register@example.com")
                .orElseThrow();

        assertThat(user.getPasswordHash())
                .isNotEqualTo("Password123");

        assertThat(passwordEncoder.matches(
                "Password123", user.getPasswordHash())).isTrue();
    }

    /** Verifies an email can be registered only once. */
    @Test
    void shouldRejectDuplicateRegistration()
            throws Exception {

        String body = registrationJson("duplicate@example.com");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    /** Verifies login returns a decodable token with the expected identity. */
    @Test
    void shouldLoginAndReturnToken() throws Exception {

        String email = "login@example.com";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson(email)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "email": "login@example.com",
                              "password": "Password123"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(result -> {
                    String body = result.getResponse()
                            .getContentAsString();

                    String token = com.jayway.jsonpath.JsonPath
                            .read(body, "$.accessToken");

                    var jwt = jwtDecoder.decode(token);

                    var user = userRepository.findByEmail(email)
                            .orElseThrow();

                    assertThat(jwt.getSubject())
                            .isEqualTo(user.getId().toString());

                    assertThat(jwt.getClaimAsString("email"))
                            .isEqualTo(email);
                });
    }

    /** Verifies unknown credentials receive an unauthorized response. */
    @Test
    void shouldRejectInvalidCredentials() throws Exception {

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "email": "unknown@example.com",
                              "password": "WrongPassword"
                            }
                            """))
                .andExpect(status().isUnauthorized());
    }

    /** Verifies invalid registration fields receive a validation response. */
    @Test
    void shouldRejectInvalidRegistration() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "name": "",
                              "email": "invalid-email",
                              "password": "123"
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    /** Verifies protected routes reject malformed bearer tokens. */
    @Test
    void shouldRejectInvalidBearerToken() throws Exception {

        mockMvc.perform(get("/api/v1/cart")
                        .header("Authorization",
                                "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Builds a registration request body for the supplied email address.
     *
     * @param email email address to include
     * @return serialized registration request
     */
    private String registrationJson(String email) {

        return """
                {
                  "name": "Test User",
                  "email": "%s",
                  "password": "Password123"
                }
                """.formatted(email);
    }

    @Test
    void shouldPreventConcurrentRegistrationWithSameEmail()
            throws Exception {

        String email = "concurrent-" + UUID.randomUUID()
                + "@example.com";

        String requestBody = """
            {
                "name": "Concurrent User",
                "email": "%s",
                "password": "Password123"
            }
            """.formatted(email);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        Callable<Integer> registrationTask = () -> {

            readyLatch.countDown();

            if (!startLatch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Registration start signal timed out");
            }

            return mockMvc.perform(
                            post("/api/v1/auth/register")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(requestBody))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };

        try {
            Future<Integer> firstRequest =
                    executor.submit(registrationTask);

            Future<Integer> secondRequest =
                    executor.submit(registrationTask);

            assertThat(readyLatch.await(10, TimeUnit.SECONDS))
                    .isTrue();

            startLatch.countDown();

            int firstStatus =
                    firstRequest.get(15, TimeUnit.SECONDS);

            int secondStatus =
                    secondRequest.get(15, TimeUnit.SECONDS);

            assertThat(new Integer[]{firstStatus, secondStatus})
                    .containsExactlyInAnyOrder(201, 409);

            Integer userCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE email = ?",
                    Integer.class,
                    email
            );

            assertThat(userCount).isEqualTo(1);

        } finally {
            executor.shutdownNow();
        }
    }
}
