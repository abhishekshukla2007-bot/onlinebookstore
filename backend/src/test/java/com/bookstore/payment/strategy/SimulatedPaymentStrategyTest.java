package com.bookstore.payment.strategy;

import com.bookstore.payment.model.PaymentResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SimulatedPaymentStrategyTest {

    private final PaymentStrategy paymentStrategy =
            new SimulatedPaymentStrategy();

    @Test
    void shouldProcessValidPaymentSuccessfully() {

        PaymentResult result = paymentStrategy.processPayment(
                new BigDecimal("599.00"));

        assertThat(result.successful()).isTrue();
        assertThat(result.reference()).startsWith("SIM-");
    }

    @Test
    void shouldRejectNegativePaymentAmount() {

        PaymentResult result = paymentStrategy.processPayment(
                new BigDecimal("-100.00"));

        assertThat(result.successful()).isFalse();
        assertThat(result.reference()).isNull();
    }

    @Test
    void shouldRejectNullPaymentAmount() {

        PaymentResult result =
                paymentStrategy.processPayment(null);

        assertThat(result.successful()).isFalse();
        assertThat(result.reference()).isNull();
    }

    @Test
    void shouldAcceptZeroAmountForFreeOrders() {

        PaymentResult result =
                paymentStrategy.processPayment(BigDecimal.ZERO);

        assertThat(result.successful()).isTrue();
        assertThat(result.reference()).startsWith("SIM-");
    }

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