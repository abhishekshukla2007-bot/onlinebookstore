package com.bookstore.security;

import com.bookstore.identity.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Creates signed access tokens for authenticated bookstore accounts.
 */
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final long expirationSeconds;

    /**
     * Creates the token issuer with its signing encoder and configured claims.
     *
     * @param jwtEncoder encoder used to sign the token
     * @param issuer value to place in the token's issuer claim
     * @param expirationSeconds token lifetime in seconds
     */
    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.expiration-seconds}")
            long expirationSeconds) {

        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
    }

    /**
     * Generates an HS256 JWT identifying the account by its database ID and
     * including its email address.
     *
     * @param user authenticated account represented by the token
     * @return compact, signed JWT string
     */
    public String generateToken(User user) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expirationSeconds))
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                        JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }

    /**
     * Returns the configured lifetime used for generated access tokens.
     *
     * @return token lifetime in seconds
     */
    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
