package com.bookstore.cart.entity;

import com.bookstore.cart.exception.CartItemNotFoundException;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.InsufficientStockException;
import com.bookstore.common.exception.InvalidRequestException;
import com.bookstore.identity.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for cart item operations, totals, validation, and encapsulation.
 */
class CartTest {


    private Cart cart;
    private Book book;

    @BeforeEach
    void setUp() {

        User user = new User(
                "Test User",
                "user@example.com",
                "encoded-password");

        cart = new Cart(user);

        book = new Book(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert Martin",
                new BigDecimal("599.00"),
                10);
    }

    @Test
    void shouldAddBookToCart() {

        cart.addItem(book, 2);

        assertThat(cart.getItems()).hasSize(1);
        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(2);
    }

    @Test
    void shouldIncreaseQuantityForExistingBook() {

        cart.addItem(book, 2);
        cart.addItem(book, 3);

        assertThat(cart.getItems()).hasSize(1);
        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(5);
    }

    @Test
    void shouldReplaceQuantity() {

        cart.addItem(book, 2);
        cart.updateItem(1L, 4);

        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(4);
    }

    @Test
    void shouldRemoveBookFromCart() {

        cart.addItem(book, 2);
        cart.removeItem(1L);

        assertThat(cart.isEmpty()).isTrue();
    }

    @Test
    void shouldCalculateCartTotal() {

        cart.addItem(book, 2);

        assertThat(cart.calculateTotal())
                .isEqualByComparingTo("1198.00");
    }

    @Test
    void shouldRejectQuantityExceedingStock() {

        assertThatThrownBy(() -> cart.addItem(book, 11))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(cart.isEmpty()).isTrue();
    }

    @Test
    void shouldRejectCombinedQuantityExceedingStock() {

        cart.addItem(book, 8);

        assertThatThrownBy(() -> cart.addItem(book, 3))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(8);
    }

    @Test
    void shouldRejectInvalidQuantity() {

        assertThatThrownBy(() -> cart.addItem(book, 0))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void shouldRejectUpdateForMissingBook() {

        assertThatThrownBy(() -> cart.updateItem(99L, 2))
                .isInstanceOf(CartItemNotFoundException.class);
    }

    @Test
    void shouldRejectRemovalForMissingBook() {

        assertThatThrownBy(() -> cart.removeItem(99L))
                .isInstanceOf(CartItemNotFoundException.class);
    }

    @Test
    void shouldNotDeductInventoryWhenAddingToCart() {

        cart.addItem(book, 5);

        assertThat(book.getAvailableStock()).isEqualTo(10);
    }

    @Test
    void shouldClearCart() {

        cart.addItem(book, 2);
        cart.clear();

        assertThat(cart.isEmpty()).isTrue();
        assertThat(cart.calculateTotal()).isZero();
    }

    @Test
    void shouldPreventExternalModificationOfItems() {

        cart.addItem(book, 2);

        assertThatThrownBy(() -> cart.getItems().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldRejectZeroQuantityDuringUpdate() {

        cart.addItem(book, 2);

        assertThatThrownBy(() ->
                cart.updateItem(book.getId(), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be positive");

        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(2);
    }

    @Test
    void shouldRejectNegativeQuantityDuringUpdate() {

        cart.addItem(book, 2);

        assertThatThrownBy(() ->
                cart.updateItem(book.getId(), -1))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(2);
    }

    @Test
    void shouldRejectQuantityOverflow() {

        Book highStockBook = new Book(
                2L,
                "9780134685991",
                "Effective Java",
                "Joshua Bloch",
                new BigDecimal("799.00"),
                Integer.MAX_VALUE);

        cart.addItem(highStockBook, Integer.MAX_VALUE);

        assertThatThrownBy(() ->
                cart.addItem(highStockBook, 1))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Requested quantity is too large");

        assertThat(cart.getItems().getFirst().getQuantity())
                .isEqualTo(Integer.MAX_VALUE);
    }
}
