package com.bookstore.cart.concurrency;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.dto.CartResponse;
import com.bookstore.cart.service.CartService;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies concurrent cart requests create a single cart and do not lose
 * quantity updates.
 */
@SpringBootTest
@ActiveProfiles("test")
class CartConcurrencyTest {

    private static final int THREAD_COUNT = 2;
    private static final int TIMEOUT_SECONDS = 15;
        private static final int INITIAL_STOCK = 20;

    @Autowired
    private CartService cartService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    private Long userId;
    private Long bookId;

    @BeforeEach
    void setUp() {

        User user = userRepository.saveAndFlush(
                new User(
                        "Concurrency Test User",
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
                        "Concurrency Test Book",
                        "Test Author",
                        new BigDecimal("500.00"),
                        INITIAL_STOCK));

        bookId = book.getId();
    }

    @Test
    void shouldCreateOnlyOneCartUnderConcurrentRequests()
            throws Exception {

        executeConcurrentAdditions(2, 2);

        CartResponse response = cartService.getCart(userId);

        assertThat(response.cartId()).isNotNull();
        assertThat(response.items()).hasSize(1);

        assertThat(response.items().getFirst().quantity())
                .isEqualTo(4);

        assertThat(response.total())
                .isEqualByComparingTo("2000.00");
    }

    @Test
    void shouldPreventLostUpdatesDuringConcurrentAdditions()
            throws Exception {

        cartService.addItem(
                userId,
                new AddCartItemRequest(bookId, 1));

        executeConcurrentAdditions(2, 3);

        CartResponse response = cartService.getCart(userId);

        assertThat(response.items()).hasSize(1);

        assertThat(response.items().getFirst().quantity())
                .isEqualTo(6);

        assertThat(response.total())
                .isEqualByComparingTo("3000.00");

        Book book = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(book.getAvailableStock())
                .isEqualTo(INITIAL_STOCK);
    }

    private void executeConcurrentAdditions(
            int firstQuantity,
            int secondQuantity) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(THREAD_COUNT);

        CountDownLatch readyLatch =
                new CountDownLatch(THREAD_COUNT);

        CountDownLatch startLatch = new CountDownLatch(1);

        try {

            Future<CartResponse> firstRequest =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        awaitStart(startLatch);

                        return cartService.addItem(
                                userId,
                                new AddCartItemRequest(
                                        bookId, firstQuantity));
                    });

            Future<CartResponse> secondRequest =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        awaitStart(startLatch);

                        return cartService.addItem(
                                userId,
                                new AddCartItemRequest(
                                        bookId, secondQuantity));
                    });

            assertThat(readyLatch.await(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .as("Both worker threads should be ready")
                    .isTrue();

            startLatch.countDown();

            CartResponse firstResponse = firstRequest.get(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS);

            CartResponse secondResponse = secondRequest.get(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS);

            assertThat(firstResponse.cartId())
                    .isEqualTo(secondResponse.cartId());

        } finally {

            startLatch.countDown();
            executor.shutdownNow();

            assertThat(executor.awaitTermination(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .as("Executor should terminate")
                    .isTrue();
        }
    }

    private void awaitStart(CountDownLatch startLatch)
            throws InterruptedException {

        if (!startLatch.await(
                TIMEOUT_SECONDS, TimeUnit.SECONDS)) {

            throw new IllegalStateException(
                    "Timed out waiting for concurrent execution");
        }
    }
}
