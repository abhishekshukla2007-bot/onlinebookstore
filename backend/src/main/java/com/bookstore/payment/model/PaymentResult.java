package com.bookstore.payment.model;

/**
 * Outcome returned by a payment strategy for a checkout attempt.
 *
 * @param successful whether the payment was processed successfully
 * @param reference payment reference, or {@code null} if none was provided
 */
public record PaymentResult(
        boolean successful,
        String reference
) {
}
