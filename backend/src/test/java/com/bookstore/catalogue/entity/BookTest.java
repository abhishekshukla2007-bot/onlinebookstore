package com.bookstore.catalogue.entity;

import com.bookstore.catalogue.exception.InsufficientStockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for book inventory validation and stock deduction behavior.
 */
class BookTest {

    private Book book;

    @BeforeEach
    void setUp() {
        book = new Book(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert Martin",
                new BigDecimal("599.00"),
                10
        );
    }

    @Test
    void shouldDeductAvailableStock() {

        book.deductStock(3);

        assertThat(book.getAvailableStock()).isEqualTo(7);
    }

    @Test
    void shouldAllowDeductionOfEntireStock() {

        book.deductStock(10);

        assertThat(book.getAvailableStock()).isZero();
    }

    @Test
    void shouldRejectDeductionWhenStockIsInsufficient() {

        assertThatThrownBy(() -> book.deductStock(11))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(book.getAvailableStock()).isEqualTo(10);
    }

    @Test
    void shouldRejectZeroQuantity() {

        assertThatThrownBy(() -> book.deductStock(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNegativeQuantity() {

        assertThatThrownBy(() -> book.deductStock(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldIdentifySufficientStock() {

        assertThat(book.hasSufficientStock(5)).isTrue();
        assertThat(book.hasSufficientStock(10)).isTrue();
        assertThat(book.hasSufficientStock(11)).isFalse();
        assertThat(book.hasSufficientStock(0)).isFalse();
    }

    @Test
    void shouldRejectNegativeInitialStock() {

        assertThatThrownBy(() -> new Book(
                2L,
                "9780134685991",
                "Effective Java",
                "Joshua Bloch",
                new BigDecimal("799.00"),
                -1
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
