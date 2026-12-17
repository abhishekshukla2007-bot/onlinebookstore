package com.bookstore.order.exception;

/**
 * Indicates that checkout was requested without any cart items.
 */
public class EmptyCartException extends RuntimeException {

    /**
     * Creates the standard empty-cart checkout failure.
     */
    public EmptyCartException() {
        super("Cannot checkout an empty cart");
    }
}