package com.bookstore.payment.exception;

/**
 * Indicates that checkout payment processing failed or returned no usable
 * payment reference.
 */
public class PaymentFailedException
        extends RuntimeException {

    /**
     * Creates a payment failure with the standard error message.
     */
    public PaymentFailedException() {
        super("Payment processing failed");
    }
}
