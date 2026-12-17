package com.bookstore.common.exception;

/**
 * Indicates that a request is syntactically valid but violates an application
 * rule.
 */
public class InvalidRequestException extends RuntimeException {

    /**
     * Creates an invalid-request failure with a client-facing explanation.
     *
     * @param message description of the violated request rule
     */
    public InvalidRequestException(String message) {
        super(message);
    }
}
