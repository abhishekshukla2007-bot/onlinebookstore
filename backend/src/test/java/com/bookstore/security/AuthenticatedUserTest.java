package com.bookstore.security;

import com.bookstore.identity.exception.InvalidCredentialsException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies valid JWT subjects are converted to customer IDs and malformed
 * identities are rejected.
 */
class AuthenticatedUserTest {

    @Test
    void shouldExtractValidUserId() {

        Jwt jwt = createJwt("123");

        assertThat(AuthenticatedUser.getId(jwt))
                .isEqualTo(123L);
    }

    @Test
    void shouldRejectNullJwt() {

        assertThatThrownBy(() ->
                AuthenticatedUser.getId(null))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void shouldRejectMissingSubject() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("email", "test@example.com")
                .build();

        assertThatThrownBy(() ->
                AuthenticatedUser.getId(jwt))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "0",
            "-1",
            "invalid-user",
            "1.5",
            "999999999999999999999999"
    })
    void shouldRejectInvalidUserId(String subject) {

        Jwt jwt = createJwt(subject);

        assertThatThrownBy(() ->
                AuthenticatedUser.getId(jwt))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    private Jwt createJwt(String subject) {

        return Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(subject)
                .build();
    }
}