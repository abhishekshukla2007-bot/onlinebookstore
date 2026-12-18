package com.bookstore.payment.exception;

public class PaymentFailedException
        extends RuntimeException {

    public PaymentFailedException() {
        super("Payment processing failed");
    }
}
