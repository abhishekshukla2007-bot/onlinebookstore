package com.bookstore.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for JWT-based security configuration.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtSecurityIntegrationTest {

    private static final String CART_URL = "/api/v1/cart";
    private static final String ORDERS_URL = "/api/v1/orders";
    private static final String BOOKS_URL = "/api/v1/books";

    private static final String VALID_SUBJECT = "1";
    private static final String BEARER_PREFIX = "Bearer ";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Value("${app.jwt.issuer}")
    private String issuer;

    private Instant now;

    @BeforeEach
    void setUp() {
        now = Instant.now();
    }

    @Test
    void shouldAllowRequestWithValidJwt() throws Exception {

        String token = createValidToken();

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectRequestWithoutJwt() throws Exception {

        mockMvc.perform(get(CART_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectExpiredJwt() throws Exception {

        String token = createToken(
                jwtEncoder,
                issuer,
                VALID_SUBJECT,
                now.minusSeconds(7200),
                now.minusSeconds(3600),
                null);

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectJwtWithInvalidSignature() throws Exception {

        SecretKeySpec incorrectKey = new SecretKeySpec(
                "x".repeat(32).getBytes(StandardCharsets.UTF_8),
                "HmacSHA256");

        JwtEncoder incorrectEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(incorrectKey));

        String token = createToken(
                incorrectEncoder,
                issuer,
                VALID_SUBJECT,
                now,
                now.plusSeconds(3600),
                null);

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectJwtWithIncorrectIssuer() throws Exception {

        String token = createToken(
                jwtEncoder,
                "untrusted-issuer",
                VALID_SUBJECT,
                now,
                now.plusSeconds(3600),
                null);

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectMalformedJwt() throws Exception {

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + "invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectJwtBeforeItsValidityPeriod() throws Exception {

        String token = createToken(
                jwtEncoder,
                issuer,
                VALID_SUBJECT,
                now,
                now.plusSeconds(7200),
                now.plusSeconds(3600));

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectJwtWithInvalidUserId() throws Exception {

        String token = createToken(
                jwtEncoder,
                issuer,
                "invalid-user",
                now,
                now.plusSeconds(3600),
                null);

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectJwtWithNegativeUserId() throws Exception {

        String token = createToken(
                jwtEncoder,
                issuer,
                "-1",
                now,
                now.plusSeconds(3600),
                null);

        mockMvc.perform(get(CART_URL)
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedOrderHistoryRequest()
            throws Exception {

        mockMvc.perform(get(ORDERS_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowPublicCatalogueWithoutJwt() throws Exception {

        mockMvc.perform(get(BOOKS_URL))
                .andExpect(status().isOk());
    }

    @Test
    void shouldDenyUndefinedEndpointEvenWithValidJwt()
            throws Exception {

        mockMvc.perform(get("/api/v1/undefined")
                        .header(HttpHeaders.AUTHORIZATION,
                                BEARER_PREFIX + createValidToken()))
                .andExpect(status().isForbidden());
    }

    private String createValidToken() {

        return createToken(
                jwtEncoder,
                issuer,
                VALID_SUBJECT,
                now,
                now.plusSeconds(3600),
                null);
    }

    private String createToken(
            JwtEncoder encoder,
            String tokenIssuer,
            String subject,
            Instant issuedAt,
            Instant expiresAt,
            Instant notBefore) {

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(tokenIssuer)
                .subject(subject)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt);

        if (notBefore != null) {
            claims.notBefore(notBefore);
        }

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return encoder.encode(
                        JwtEncoderParameters.from(header, claims.build()))
                .getTokenValue();
    }
}