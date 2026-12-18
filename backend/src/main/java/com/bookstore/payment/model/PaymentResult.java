package com.bookstore.payment.model;

public record PaymentResult(
        boolean successful,
        String reference
) {
}
