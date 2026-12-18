package com.bookstore.cart.service;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.dto.CartResponse;
import com.bookstore.cart.dto.UpdateCartItemRequest;
import com.bookstore.cart.entity.Cart;
import com.bookstore.cart.exception.CartItemNotFoundException;
import com.bookstore.cart.repository.CartRepository;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.exception.InsufficientStockException;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.exception.InvalidCredentialsException;
import com.bookstore.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for cart service workflows and their customer, catalogue, and
 * persistence interactions.
 */
@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BOOK_ID = 1L;
    private static final Long UNKNOWN_BOOK_ID = 999L;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Book book;
    private Cart cart;

    @BeforeEach
    void setUp() {

        user = new User(
                "Test User",
                "user@example.com",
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
    void shouldReturnEmptyCartWhenCartDoesNotExist() {

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        CartResponse response = cartService.getCart(USER_ID);

        assertThat(response.cartId()).isNull();
        assertThat(response.items()).isEmpty();
        assertThat(response.total()).isZero();
    }

    @Test
    void shouldReturnExistingCart() {

        cart.addItem(book, 2);

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        CartResponse response = cartService.getCart(USER_ID);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().quantity())
                .isEqualTo(2);

        assertThat(response.total())
                .isEqualByComparingTo("1198.00");
    }

    @Test
    void shouldCreateCartWhenAddingFirstBook() {

        mockUserLock();

        when(bookRepository.findById(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        mockCartSave();

        CartResponse response = cartService.addItem(
                USER_ID,
                new AddCartItemRequest(BOOK_ID, 2));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().quantity())
                .isEqualTo(2);

        assertThat(response.total())
                .isEqualByComparingTo("1198.00");

        verify(userRepository).findByIdForUpdate(USER_ID);
        verify(cartRepository).saveAndFlush(any(Cart.class));
    }

    @Test
    void shouldIncreaseQuantityInExistingCart() {

        cart.addItem(book, 2);

        mockUserLock();

        when(bookRepository.findById(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        mockCartSave();

        CartResponse response = cartService.addItem(
                USER_ID,
                new AddCartItemRequest(BOOK_ID, 3));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().quantity())
                .isEqualTo(5);

        assertThat(response.total())
                .isEqualByComparingTo("2995.00");
    }

    @Test
    void shouldRejectUnknownBook() {

        mockUserLock();

        when(bookRepository.findById(UNKNOWN_BOOK_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.addItem(
                USER_ID,
                new AddCartItemRequest(UNKNOWN_BOOK_ID, 1)))
                .isInstanceOf(BookNotFoundException.class);

        verifyNoInteractions(cartRepository);
    }

    @Test
    void shouldRejectUnknownUser() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.addItem(
                USER_ID,
                new AddCartItemRequest(BOOK_ID, 1)))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(bookRepository, cartRepository);
    }

    @Test
    void shouldRejectQuantityExceedingStock() {

        mockUserLock();

        when(bookRepository.findById(BOOK_ID))
                .thenReturn(Optional.of(book));

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> cartService.addItem(
                USER_ID,
                new AddCartItemRequest(BOOK_ID, 11)))
                .isInstanceOf(InsufficientStockException.class);

        verify(cartRepository, never())
                .saveAndFlush(any(Cart.class));

        assertThat(cart.isEmpty()).isTrue();
    }

    @Test
    void shouldUpdateExistingItemQuantity() {

        cart.addItem(book, 2);

        mockUserLock();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        CartResponse response = cartService.updateItem(
                USER_ID,
                BOOK_ID,
                new UpdateCartItemRequest(4));

        assertThat(response.items().getFirst().quantity())
                .isEqualTo(4);

        assertThat(response.total())
                .isEqualByComparingTo("2396.00");
    }

    @Test
    void shouldRejectUpdateWhenCartDoesNotExist() {

        mockUserLock();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.updateItem(
                USER_ID,
                BOOK_ID,
                new UpdateCartItemRequest(2)))
                .isInstanceOf(CartItemNotFoundException.class);
    }

    @Test
    void shouldRemoveExistingItem() {

        cart.addItem(book, 2);

        mockUserLock();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        cartService.removeItem(USER_ID, BOOK_ID);

        assertThat(cart.isEmpty()).isTrue();
        assertThat(cart.calculateTotal()).isZero();
    }

    @Test
    void shouldRejectRemovalWhenItemDoesNotExist() {

        mockUserLock();

        when(cartRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(cart));

        assertThatThrownBy(() ->
                cartService.removeItem(USER_ID, BOOK_ID))
                .isInstanceOf(CartItemNotFoundException.class);
    }

    private void mockUserLock() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private void mockCartSave() {

        when(cartRepository.saveAndFlush(any(Cart.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }
}
