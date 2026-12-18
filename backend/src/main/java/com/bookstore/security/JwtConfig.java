package com.bookstore.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Configures the secret key and JWT encoder and decoder used by the API.
 */
@Configuration
public class JwtConfig {

    /**
     * Creates the JWT encoder and decoder configuration.
     */
    public JwtConfig() {
    }

    /**
     * Builds the HMAC-SHA256 signing key from the configured UTF-8 secret.
     *
     * @param secret configured JWT signing secret
     * @return key used to sign and verify JWTs
     * @throws IllegalArgumentException if the secret is shorter than 32 bytes
     */
    @Bean
    public SecretKey jwtSecretKey(
            @Value("${app.jwt.secret}") String secret) {

        byte[] key = secret.getBytes(StandardCharsets.UTF_8);

        if (key.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes");
        }

        return new SecretKeySpec(key, "HmacSHA256");
    }

    /**
     * Creates a Nimbus encoder that signs tokens with the configured secret.
     *
     * @param secretKey HMAC signing key
     * @return JWT encoder
     */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey secretKey) {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey));
    }

    /**
     * Creates a decoder that verifies HS256 signatures and the configured
     * issuer.
     *
     * @param secretKey HMAC verification key
     * @param issuer required issuer claim
     * @return configured JWT decoder
     */
    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey secretKey,
            @Value("${app.jwt.issuer}") String issuer) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(issuer));

        return decoder;
    }
}
