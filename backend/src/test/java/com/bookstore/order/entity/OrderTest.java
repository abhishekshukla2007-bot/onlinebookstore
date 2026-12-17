package com.bookstore.order.entity;

import com.bookstore.cart.entity.Cart;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.identity.entity.User;
import com.bookstore.order.exception.EmptyCartException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for order construction, totals, item snapshots, and immutability.
 */
class OrderTest {

    private static final String IDEMPOTENCY_KEY =
            "test-checkout-key";

    private User user;
    private Cart cart;
    private Book book;

    @BeforeEach
    void setUp() {

        user = new User(
                "Test User",
                "order@example.com",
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
    void shouldCreateConfirmedOrderFromCart() {

        cart.addItem(book, 2);

        Order order = createOrder();

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.CONFIRMED);

        assertThat(order.getItems()).hasSize(1);

        assertThat(order.getTotalAmount())
                .isEqualByComparingTo("1198.00");

        assertThat(order.getIdempotencyKey())
                .isEqualTo(IDEMPOTENCY_KEY);
    }

    @Test
    void shouldCaptureBookDetailsAsSnapshot() {

        cart.addItem(book, 2);

        OrderItem item = createOrder()
                .getItems().getFirst();

        assertThat(item.getBookId()).isEqualTo(1L);

        assertThat(item.getBookTitle())
                .isEqualTo("Clean Code");

        assertThat(item.getUnitPrice())
                .isEqualByComparingTo("599.00");

        assertThat(item.getQuantity()).isEqualTo(2);

        assertThat(item.getSubtotal())
                .isEqualByComparingTo("1198.00");
    }

    @Test
    void shouldUseCurrentLockedBookPrice() {

        cart.addItem(book, 2);

        Book updatedBook = new Book(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert Martin",
                new BigDecimal("699.00"),
                10);

        Order order = Order.fromCart(
                user,
                cart,
                Map.of(1L, updatedBook),
                IDEMPOTENCY_KEY);

        assertThat(order.getTotalAmount())
                .isEqualByComparingTo("1398.00");
    }

    @Test
    void shouldCalculateTotalForMultipleBooks() {

        Book secondBook = new Book(
                2L,
                "9780134685991",
                "Effective Java",
                "Joshua Bloch",
                new BigDecimal("799.00"),
                10);

        cart.addItem(book, 2);
        cart.addItem(secondBook, 1);

        Order order = Order.fromCart(
                user,
                cart,
                Map.of(1L, book, 2L, secondBook),
                IDEMPOTENCY_KEY);

        assertThat(order.getItems()).hasSize(2);

        assertThat(order.getTotalAmount())
                .isEqualByComparingTo("1997.00");
    }

    @Test
    void shouldRejectEmptyCart() {

        assertThatThrownBy(this::createOrder)
                .isInstanceOf(EmptyCartException.class);
    }

    @Test
    void shouldRejectMissingLockedBook() {

        cart.addItem(book, 2);

        assertThatThrownBy(() -> Order.fromCart(
                user, cart, Map.of(), IDEMPOTENCY_KEY))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldProtectOrderItemsFromModification() {

        cart.addItem(book, 2);

        Order order = createOrder();

        assertThatThrownBy(() -> order.getItems().clear())
                .isInstanceOf(
                        UnsupportedOperationException.class);
    }

    @Test
    void shouldNotModifyCartOrStockDuringOrderCreation() {

        cart.addItem(book, 2);

        createOrder();

        assertThat(book.getAvailableStock()).isEqualTo(10);
        assertThat(cart.getItems()).hasSize(1);
    }

    private Order createOrder() {

        return Order.fromCart(
                user,
                cart,
                Map.of(1L, book),
                IDEMPOTENCY_KEY);
    }
}
