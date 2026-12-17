package com.bookstore.order.transaction;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.service.CartService;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.order.entity.Order;
import com.bookstore.order.repository.OrderRepository;
import com.bookstore.order.service.OrderService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/**
 * Verifies a failed checkout rolls back order, stock, and cart changes and
 * that a retry with the same idempotency key can succeed.
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderRollbackTest {

    private static final int INITIAL_STOCK = 10;
    private static final int PURCHASE_QUANTITY = 2;
    private static final String KEY = "rollback-test-key";

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoSpyBean
    private OrderRepository orderRepository;

    private Long userId;
    private Long bookId;

    @BeforeEach
    void setUp() {

        User user = userRepository.saveAndFlush(
                new User(
                        "Rollback Test User",
                        UUID.randomUUID() + "@example.com",
                        "unused-test-password-hash"));

        userId = user.getId();

        String isbn = Long.toString(
                ThreadLocalRandom.current().nextLong(
                        1_000_000_000_000L,
                        10_000_000_000_000L));

        Book book = bookRepository.saveAndFlush(
                new Book(
                        null,
                        isbn,
                        "Rollback Test Book",
                        "Test Author",
                        new BigDecimal("500.00"),
                        INITIAL_STOCK));

        bookId = book.getId();

        cartService.addItem(
                userId,
                new AddCartItemRequest(
                        bookId, PURCHASE_QUANTITY));
    }

    @Test
    void shouldRollbackCheckoutAndAllowRetryAfterFailure() {

        AtomicBoolean failFirstAttempt =
                new AtomicBoolean(true);

        doAnswer(invocation -> {

            Order order = invocation.getArgument(0);

            // Execute real persistence and flush operations.
            Order savedOrder = orderRepository.save(order);
            orderRepository.flush();

            if (failFirstAttempt.getAndSet(false)) {

                throw new DataAccessResourceFailureException(
                        "Simulated failure after database flush");
            }

            return savedOrder;

        }).when(orderRepository)
                .saveAndFlush(any(Order.class));

        assertThatThrownBy(() ->
                orderService.checkout(userId, KEY))
                .isInstanceOf(
                        DataAccessResourceFailureException.class);

        // Verify database state after transaction rollback.
        assertThat(getAvailableStock())
                .isEqualTo(INITIAL_STOCK);

        assertThat(getOrderCount()).isZero();

        assertThat(orderRepository
                .findByUserIdAndIdempotencyKey(userId, KEY))
                .isEmpty();

        assertThat(cartService.getCart(userId).items())
                .hasSize(1);

        assertThat(cartService.getCart(userId)
                .items().getFirst().quantity())
                .isEqualTo(PURCHASE_QUANTITY);

        // Retry using the original idempotency key.
        var response = orderService.checkout(userId, KEY);

        assertThat(response.orderId()).isNotNull();

        assertThat(getAvailableStock())
                .isEqualTo(INITIAL_STOCK - PURCHASE_QUANTITY);

        assertThat(getOrderCount()).isEqualTo(1);

        assertThat(cartService.getCart(userId).items())
                .isEmpty();
    }

    private int getAvailableStock() {

        return bookRepository.findById(bookId)
                .orElseThrow()
                .getAvailableStock();
    }

    private long getOrderCount() {

        return orderRepository
                .findByUserId(userId, PageRequest.of(0, 10))
                .getTotalElements();
    }
}