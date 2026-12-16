package com.bookstore.identity.exception;

/**
 * Indicates that the supplied login credentials do not authenticate an
 * account.
 */
public class InvalidCredentialsException
        extends RuntimeException {

    /**
     * Creates a generic authentication failure that does not reveal whether
     * the email address or password was incorrect.
     */
    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}