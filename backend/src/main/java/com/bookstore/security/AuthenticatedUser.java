package com.bookstore.security;

import com.bookstore.identity.exception.InvalidCredentialsException;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Extracts and validates the customer identifier from an authenticated JWT.
 */
public final class AuthenticatedUser {

    /**
     * Prevents instantiation of this utility class.
     */
    private AuthenticatedUser() {
    }

    /**
     * Returns the positive numeric user identifier in the JWT subject claim.
     *
     * @param jwt authenticated token to inspect
     * @return the user identifier from the token subject
     * @throws InvalidCredentialsException if the token or its subject is
     *         missing or does not contain a positive integer
     */
    public static Long getId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            throw new InvalidCredentialsException();
        }

        try {

            long userId = Long.parseLong(jwt.getSubject());

            if (userId <= 0) {
                throw new InvalidCredentialsException();
            }

            return userId;

        } catch (NumberFormatException exception) {
            throw new InvalidCredentialsException();
        }
    }
}