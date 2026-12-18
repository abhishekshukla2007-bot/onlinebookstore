package com.bookstore.payment.strategy;

import com.bookstore.payment.model.PaymentResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests simulated payment outcomes for valid, invalid, and zero amounts,
 * including uniqueness of generated references.
 */
class SimulatedPaymentStrategyTest {

    private final PaymentStrategy paymentStrategy =
            new SimulatedPaymentStrategy();

    /** Verifies that a positive amount produces a simulated reference. */
    @Test
    void shouldProcessValidPaymentSuccessfully() {

        PaymentResult result = paymentStrategy.processPayment(
                new BigDecimal("599.00"));

        assertThat(result.successful()).isTrue();
        assertThat(result.reference()).startsWith("SIM-");
    }

    /** Verifies that a negative amount is rejected without a reference. */
    @Test
    void shouldRejectNegativePaymentAmount() {

        PaymentResult result = paymentStrategy.processPayment(
                new BigDecimal("-100.00"));

        assertThat(result.successful()).isFalse();
        assertThat(result.reference()).isNull();
    }

    /** Verifies that a missing amount is rejected without a reference. */
    @Test
    void shouldRejectNullPaymentAmount() {

        PaymentResult result =
                paymentStrategy.processPayment(null);

        assertThat(result.successful()).isFalse();
        assertThat(result.reference()).isNull();
    }

    /** Verifies that zero-value orders can be processed. */
    @Test
    void shouldAcceptZeroAmountForFreeOrders() {

        PaymentResult result =
                paymentStrategy.processPayment(BigDecimal.ZERO);

        assertThat(result.successful()).isTrue();
        assertThat(result.reference()).startsWith("SIM-");
    }

    /** Verifies that successive payments receive distinct references. */
    @Test
    void shouldGenerateUniquePaymentReferences() {

        BigDecimal amount = new BigDecimal("599.00");

        PaymentResult first =
                paymentStrategy.processPayment(amount);

        PaymentResult second =
                paymentStrategy.processPayment(amount);

        assertThat(first.reference())
                .isNotEqualTo(second.reference());
    }
}