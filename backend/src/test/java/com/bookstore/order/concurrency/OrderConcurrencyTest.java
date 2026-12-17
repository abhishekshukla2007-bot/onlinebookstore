package com.bookstore.order.concurrency;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.service.CartService;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.InsufficientStockException;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.order.dto.OrderResponse;
import com.bookstore.order.exception.EmptyCartException;
import com.bookstore.order.repository.OrderRepository;
import com.bookstore.order.service.OrderService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises simultaneous checkouts to verify inventory locking, idempotency,
 * and consistent handling of competing cart submissions.
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderConcurrencyTest {

    private static final int THREAD_COUNT = 2;
    private static final int TIMEOUT_SECONDS = 15;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private OrderRepository orderRepository;

    private Long firstUserId;
    private Long secondUserId;
    private Long bookId;

    @BeforeEach
    void setUp() {

        firstUserId = createUser();
        secondUserId = createUser();
        bookId = createBook(5);
    }

    @Test
    void shouldPreventOversellingDuringConcurrentCheckout()
            throws Exception {

        addBook(firstUserId, bookId, 4);
        addBook(secondUserId, bookId, 3);

        List<CheckoutResult> results = executeConcurrently(
                () -> checkout(firstUserId, "order-a"),
                () -> checkout(secondUserId, "order-b"));

        assertThat(results)
                .filteredOn(CheckoutResult::successful)
                .hasSize(1);

        assertThat(results)
                .filteredOn(result -> !result.successful())
                .hasSize(1)
                .allSatisfy(result ->
                        assertThat(result.failure())
                                .isInstanceOf(
                                        InsufficientStockException.class));

        CheckoutResult winner = results.stream()
                .filter(CheckoutResult::successful)
                .findFirst()
                .orElseThrow();

        CheckoutResult loser = results.stream()
                .filter(result -> !result.successful())
                .findFirst()
                .orElseThrow();

        int purchasedQuantity =
                winner.order().items().getFirst().quantity();

        assertThat(getStock(bookId))
                .isEqualTo(5 - purchasedQuantity)
                .isNotNegative();

        assertThat(getOrderCount(firstUserId)
                + getOrderCount(secondUserId)).isEqualTo(1);

        assertThat(cartService.getCart(winner.userId()).items())
                .isEmpty();

        assertThat(cartService.getCart(loser.userId()).items())
                .hasSize(1);
    }

    @Test
    void shouldCreateOnlyOneOrderForConcurrentDuplicateRequests()
            throws Exception {

        addBook(firstUserId, bookId, 2);

        List<CheckoutResult> results = executeConcurrently(
                () -> checkout(firstUserId, "same-key"),
                () -> checkout(firstUserId, "same-key"));

        assertThat(results)
                .allMatch(CheckoutResult::successful);

        assertThat(results.get(0).order().orderId())
                .isEqualTo(results.get(1).order().orderId());

        assertThat(getOrderCount(firstUserId)).isEqualTo(1);
        assertThat(getStock(bookId)).isEqualTo(3);

        assertThat(cartService.getCart(firstUserId).items())
                .isEmpty();
    }

    @Test
    void shouldPreventDoubleCheckoutWithDifferentKeys()
            throws Exception {

        addBook(firstUserId, bookId, 2);

        List<CheckoutResult> results = executeConcurrently(
                () -> checkout(firstUserId, "first-key"),
                () -> checkout(firstUserId, "second-key"));

        assertThat(results)
                .filteredOn(CheckoutResult::successful)
                .hasSize(1);

        assertThat(results)
                .filteredOn(result -> !result.successful())
                .hasSize(1)
                .allSatisfy(result ->
                        assertThat(result.failure())
                                .isInstanceOf(
                                        EmptyCartException.class));

        assertThat(getOrderCount(firstUserId)).isEqualTo(1);
        assertThat(getStock(bookId)).isEqualTo(3);
    }

    @Test
    void shouldCheckoutBooksAddedInDifferentOrders()
            throws Exception {

        Long secondBookId = createBook(5);

        addBook(firstUserId, bookId, 1);
        addBook(firstUserId, secondBookId, 1);

        // Reverse insertion order for the second customer.
        addBook(secondUserId, secondBookId, 1);
        addBook(secondUserId, bookId, 1);

        List<CheckoutResult> results = executeConcurrently(
                () -> checkout(firstUserId, "multi-book-a"),
                () -> checkout(secondUserId, "multi-book-b"));

        assertThat(results)
                .allMatch(CheckoutResult::successful);

        assertThat(getStock(bookId)).isEqualTo(3);
        assertThat(getStock(secondBookId)).isEqualTo(3);

        assertThat(getOrderCount(firstUserId)).isEqualTo(1);
        assertThat(getOrderCount(secondUserId)).isEqualTo(1);
    }

    private CheckoutResult checkout(Long userId, String key) {

        try {

            OrderResponse order =
                    orderService.checkout(userId, key);

            return new CheckoutResult(userId, order, null);

        } catch (InsufficientStockException |
                 EmptyCartException exception) {

            return new CheckoutResult(userId, null, exception);
        }
    }

    private List<CheckoutResult> executeConcurrently(
            Callable<CheckoutResult> firstTask,
            Callable<CheckoutResult> secondTask) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(THREAD_COUNT);

        CountDownLatch readyLatch =
                new CountDownLatch(THREAD_COUNT);

        CountDownLatch startLatch = new CountDownLatch(1);

        try {

            Future<CheckoutResult> firstFuture =
                    executor.submit(() -> {

                        readyLatch.countDown();
                        awaitStart(startLatch);

                        return firstTask.call();
                    });

            Future<CheckoutResult> secondFuture =
                    executor.submit(() -> {

                        readyLatch.countDown();
                        awaitStart(startLatch);

                        return secondTask.call();
                    });

            assertThat(readyLatch.await(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .as("Both checkout threads should be ready")
                    .isTrue();

            startLatch.countDown();

            return List.of(
                    firstFuture.get(
                            TIMEOUT_SECONDS, TimeUnit.SECONDS),
                    secondFuture.get(
                            TIMEOUT_SECONDS, TimeUnit.SECONDS));

        } finally {

            startLatch.countDown();
            executor.shutdownNow();

            assertThat(executor.awaitTermination(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .isTrue();
        }
    }

    private void awaitStart(CountDownLatch startLatch)
            throws InterruptedException {

        if (!startLatch.await(
                TIMEOUT_SECONDS, TimeUnit.SECONDS)) {

            throw new IllegalStateException(
                    "Timed out waiting for concurrent checkout");
        }
    }

    private Long createUser() {

        return userRepository.saveAndFlush(
                        new User(
                                "Concurrency Test User",
                                UUID.randomUUID() + "@example.com",
                                "unused-test-password-hash"))
                .getId();
    }

    private Long createBook(int stock) {

        String isbn = Long.toString(
                ThreadLocalRandom.current().nextLong(
                        1_000_000_000_000L,
                        10_000_000_000_000L));

        return bookRepository.saveAndFlush(
                        new Book(
                                null,
                                isbn,
                                "Concurrency Test Book",
                                "Test Author",
                                new BigDecimal("500.00"),
                                stock))
                .getId();
    }

    private void addBook(
            Long userId, Long bookId, int quantity) {

        cartService.addItem(
                userId,
                new AddCartItemRequest(bookId, quantity));
    }

    private int getStock(Long id) {

        return bookRepository.findById(id)
                .orElseThrow()
                .getAvailableStock();
    }

    private long getOrderCount(Long userId) {

        return orderRepository
                .findByUserId(userId, PageRequest.of(0, 10))
                .getTotalElements();
    }

    /**
     * Captures either the order produced by a concurrent checkout or its
     * expected business failure.
     *
     * @param userId customer whose checkout completed
     * @param order successful order response, or {@code null} on failure
     * @param failure expected checkout failure, or {@code null} on success
     */
    private record CheckoutResult(
            Long userId,
            OrderResponse order,
            RuntimeException failure) {

        /**
         * Indicates whether this checkout produced an order.
         *
         * @return {@code true} when the checkout succeeded
         */
        boolean successful() {
            return order != null;
        }
    }
}
