package com.bookstore.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies CORS origin, preflight, and authentication behavior for API routes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:3000,http://localhost:5173"
})
class CorsIntegrationTest {

    private static final String ALLOWED_ORIGIN =
            "http://localhost:3000";

    private static final String SECOND_ALLOWED_ORIGIN =
            "http://localhost:5173";

    private static final String DISALLOWED_ORIGIN =
            "https://untrusted.example.com";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldAllowConfiguredOriginForPublicApi() throws Exception {
        mockMvc.perform(get("/api/v1/books")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        ALLOWED_ORIGIN));
    }

    @Test
    void shouldAllowSecondConfiguredOrigin() throws Exception {
        mockMvc.perform(get("/api/v1/books")
                        .header(HttpHeaders.ORIGIN, SECOND_ALLOWED_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        SECOND_ALLOWED_ORIGIN));
    }

    @Test
    void shouldRejectUnconfiguredOrigin() throws Exception {
        mockMvc.perform(get("/api/v1/books")
                        .header(HttpHeaders.ORIGIN, DISALLOWED_ORIGIN))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldAllowPreflightForProtectedCartApi() throws Exception {
        mockMvc.perform(options("/api/v1/cart/items")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        ALLOWED_ORIGIN));
    }

    @Test
    void shouldAllowIdempotencyKeyHeaderForCheckout() throws Exception {
        mockMvc.perform(options("/api/v1/orders/checkout")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                "Authorization, Content-Type, Idempotency-Key"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        ALLOWED_ORIGIN));
    }

    @Test
    void shouldRejectPreflightFromUnconfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/cart/items")
                        .header(HttpHeaders.ORIGIN, DISALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldNotBypassAuthenticationForAllowedOrigin() throws Exception {
        mockMvc.perform(get("/api/v1/cart")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        ALLOWED_ORIGIN));
    }

    @Test
    void shouldAllowNonBrowserRequestsWithoutOrigin() throws Exception {
        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectUnsupportedHttpMethodInPreflight() throws Exception {
        mockMvc.perform(options("/api/v1/cart/items")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                "PATCH"))
                .andExpect(status().isForbidden());
    }
}