package com.bookstore.security;

import com.bookstore.identity.exception.InvalidCredentialsException;

import org.springframework.security.oauth2.jwt.Jwt;

public final class AuthenticatedUser {

    private AuthenticatedUser() {
    }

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