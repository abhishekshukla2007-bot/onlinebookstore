package com.bookstore.payment.strategy;

import com.bookstore.payment.model.PaymentResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Simulates payment processing without communicating
 * with an external payment provider.
 */
@Component
public class SimulatedPaymentStrategy
        implements PaymentStrategy {

    private static final String REFERENCE_PREFIX = "SIM-";

    @Override
    public PaymentResult processPayment(BigDecimal amount) {

        if (amount == null || amount.signum() < 0) {
            return new PaymentResult(false, null);
        }

        return new PaymentResult(
                true,
                REFERENCE_PREFIX + UUID.randomUUID()
        );
    }
}