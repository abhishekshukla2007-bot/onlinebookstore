package com.bookstore.payment.strategy;

import com.bookstore.payment.model.PaymentResult;
import java.math.BigDecimal;

/**
 * Defines payment processing for an order total.
 * Implementations return the outcome and any payment reference.
 */
public interface PaymentStrategy {

    /**
     * Processes payment for the specified order amount.
     *
     * @param amount total order amount
     * @return payment processing result
     */
    PaymentResult processPayment(BigDecimal amount);
}
