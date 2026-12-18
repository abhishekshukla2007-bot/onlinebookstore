package com.bookstore.order.service;

import com.bookstore.cart.entity.Cart;
import com.bookstore.cart.repository.CartRepository;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.exception.InsufficientStockException;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.common.exception.InvalidRequestException;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.exception.InvalidCredentialsException;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.order.entity.Order;
import com.bookstore.order.entity.OrderStatus;
import com.bookstore.order.exception.EmptyCartException;
import com.bookstore.order.exception.OrderNotFoundException;
import com.bookstore.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import com.bookstore.payment.strategy.PaymentStrategy;
import com.bookstore.payment.model.PaymentResult;
import com.bookstore.payment.exception.PaymentFailedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for checkout orchestration and customer-scoped order retrieval.
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BOOK_ID = 1L;
    private static final Long ORDER_ID = 10L;
    private static final String KEY = "checkout-test-001";

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PaymentStrategy paymentStrategy;

    @InjectMocks
    private OrderService orderService;

    private User user;
    private Book book;
    private Cart cart;

    @BeforeEach
    void setUp() {

        user = new User(
                "Test User",
                "order@example.com",
                "encoded-password");

        book = new Book(
                BOOK_ID,
                "9780132350884",
                "Clean Code",
                "Robert Martin",
                new BigDecimal("599.00"),
                10);

        cart = new Cart(user);
    }

    @Test
    void shouldCheckoutSuccessfully() {

        cart.addItem(book, 2);

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        when(bookRepository.findByIdForUpdate(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(new PaymentResult(true, "SIM-TEST-123"));

        mockOrderSave();

        var response = orderService.checkout(USER_ID, KEY);

        assertThat(response.status())
                .isEqualTo(OrderStatus.CONFIRMED);

        assertThat(response.totalAmount())
                .isEqualByComparingTo("1198.00");

        assertThat(response.items()).hasSize(1);
        assertThat(book.getAvailableStock()).isEqualTo(8);
        assertThat(cart.isEmpty()).isTrue();

        verify(orderRepository).saveAndFlush(any(Order.class));
    }

    @Test
    void shouldRejectCheckoutWhenPaymentFails() {

        cart.addItem(book, 2);

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        when(bookRepository.findByIdForUpdate(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(new PaymentResult(false, null));

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, KEY))
                .isInstanceOf(PaymentFailedException.class);

        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void shouldReturnExistingOrderForSameIdempotencyKey() {

        Order existingOrder = createOrder();

        mockUserLock();

        when(orderRepository
                .findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenReturn(Optional.of(existingOrder));

        var response = orderService.checkout(USER_ID, KEY);

        assertThat(response.totalAmount())
                .isEqualByComparingTo("1198.00");

        verifyNoInteractions(cartRepository, bookRepository);

        verify(orderRepository, never())
                .saveAndFlush(any(Order.class));

        assertThat(book.getAvailableStock()).isEqualTo(10);
    }

    @Test
    void shouldRejectUnknownUser() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, KEY))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(
                cartRepository, bookRepository, orderRepository);
    }

    @Test
    void shouldRejectNonExistentCart() {

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, KEY))
                .isInstanceOf(EmptyCartException.class);

        verifyNoInteractions(bookRepository);
    }

    @Test
    void shouldRejectEmptyCart() {

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, KEY))
                .isInstanceOf(EmptyCartException.class);

        verifyNoInteractions(bookRepository);
    }

    @Test
    void shouldRejectMissingBook() {

        cart.addItem(book, 2);

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        when(bookRepository.findByIdForUpdate(BOOK_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, KEY))
                .isInstanceOf(BookNotFoundException.class);

        verify(orderRepository, never())
                .saveAndFlush(any(Order.class));
    }

    @Test
    void shouldRejectInsufficientStockWithoutClearingCart() {

        cart.addItem(book, 5);

        // Simulate another customer purchasing 7 copies.
        book.deductStock(7);

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        when(bookRepository.findByIdForUpdate(BOOK_ID))
                .thenReturn(Optional.of(book));

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, KEY))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(book.getAvailableStock()).isEqualTo(3);
        assertThat(cart.getItems()).hasSize(1);

        verify(orderRepository, never())
                .saveAndFlush(any(Order.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectInvalidIdempotencyKey(String key) {

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, key))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(
                userRepository,
                cartRepository,
                bookRepository,
                orderRepository);
    }

    @Test
    void shouldRejectIdempotencyKeyExceedingMaximumLength() {

        assertThatThrownBy(() ->
                orderService.checkout(USER_ID, "x".repeat(101)))
                .isInstanceOf(InvalidRequestException.class);

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldLockBooksInAscendingIdOrder() {

        Book secondBook = new Book(
                2L,
                "9780134685991",
                "Effective Java",
                "Joshua Bloch",
                new BigDecimal("799.00"),
                10);

        // Deliberately add books in reverse ID order.
        cart.addItem(secondBook, 1);
        cart.addItem(book, 2);

        mockNewCheckout();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        when(bookRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(book));

        when(bookRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(secondBook));

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(new PaymentResult(true, "SIM-TEST-123"));

        mockOrderSave();

        orderService.checkout(USER_ID, KEY);

        InOrder sequence = inOrder(
                userRepository, bookRepository);

        sequence.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        sequence.verify(bookRepository)
                .findByIdForUpdate(1L);

        sequence.verify(bookRepository)
                .findByIdForUpdate(2L);

        assertThat(book.getAvailableStock()).isEqualTo(8);
        assertThat(secondBook.getAvailableStock()).isEqualTo(9);
    }

    @Test
    void shouldReturnPaginatedOrderHistory() {

        Order order = createOrder();

        var pageable = PageRequest.of(0, 10);

        when(orderRepository.findByUserId(USER_ID, pageable))
                .thenReturn(new PageImpl<>(
                        List.of(order), pageable, 1));

        var response = orderService.getOrders(USER_ID, pageable);

        assertThat(response.content()).hasSize(1);
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
    }

    @Test
    void shouldReturnOrderDetails() {

        Order order = createOrder();

        when(orderRepository.findByIdAndUserId(ORDER_ID, USER_ID))
                .thenReturn(Optional.of(order));

        var response = orderService.getOrder(USER_ID, ORDER_ID);

        assertThat(response.status())
                .isEqualTo(OrderStatus.CONFIRMED);

        assertThat(response.totalAmount())
                .isEqualByComparingTo("1198.00");
    }

    @Test
    void shouldRejectOrderNotOwnedByUser() {

        when(orderRepository.findByIdAndUserId(ORDER_ID, USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.getOrder(USER_ID, ORDER_ID))
                .isInstanceOf(OrderNotFoundException.class);
    }

    private Order createOrder() {

        cart.addItem(book, 2);

        return Order.fromCart(
                user, cart, Map.of(BOOK_ID, book), KEY);
    }

    private void mockUserLock() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private void mockNewCheckout() {

        mockUserLock();

        when(orderRepository
                .findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenReturn(Optional.empty());
    }

    private void mockOrderSave() {

        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }
}