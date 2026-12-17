
package com.bookstore.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for JWT configuration, including secret key validation and
 * encoder/decoder creation.
 */
class JwtConfigTest {

    private final JwtConfig jwtConfig = new JwtConfig();

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "short-secret",
            "1234567890123456789012345678901"
    })
    void shouldRejectSecretShorterThan32Bytes(String secret) {

        assertThatThrownBy(() ->
                jwtConfig.jwtSecretKey(secret))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "JWT secret must contain at least 32 bytes");
    }

    @Test
    void shouldAcceptValidSecret() {

        SecretKey secretKey =
                jwtConfig.jwtSecretKey("x".repeat(32));

        assertThat(secretKey.getAlgorithm())
                .isEqualTo("HmacSHA256");

        assertThat(secretKey.getEncoded())
                .hasSize(32);
    }

    @Test
    void shouldCreateJwtEncoderAndDecoder() {

        SecretKey secretKey =
                jwtConfig.jwtSecretKey("x".repeat(32));

        assertThat(jwtConfig.jwtEncoder(secretKey))
                .isNotNull();

        assertThat(jwtConfig.jwtDecoder(
                secretKey, "onlinebookstore"))
                .isNotNull();
    }
}
