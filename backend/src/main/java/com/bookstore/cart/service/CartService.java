
package com.bookstore.cart.service;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.dto.CartResponse;
import com.bookstore.cart.dto.UpdateCartItemRequest;
import com.bookstore.cart.entity.Cart;
import com.bookstore.cart.exception.CartItemNotFoundException;
import com.bookstore.cart.mapper.CartMapper;
import com.bookstore.cart.repository.CartRepository;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.exception.InvalidCredentialsException;
import com.bookstore.identity.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service class for managing shopping cart operations.
 * Provides methods to retrieve, add, update, and remove items from the cart.
 */
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    /**
     * Constructs a new CartService instance with the specified repositories.
     *
     * @param cartRepository the repository for managing carts
     * @param bookRepository the repository for managing books
     * @param userRepository the repository for managing users
     */
    public CartService(
            CartRepository cartRepository,
            BookRepository bookRepository,
            UserRepository userRepository) {

        this.cartRepository = cartRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves the shopping cart for the specified user.
     *
     * @param userId the ID of the user whose cart is to be retrieved
     * @return a {@link CartResponse} representing the user's cart
     */
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {

        return cartRepository.findByUserId(userId)
                .map(CartMapper::toResponse)
                .orElseGet(CartMapper::emptyCart);
    }

    /*
     * Adds an item to the user's shopping cart.
     *
     * @param userId  the ID of the user whose cart is to be updated
     * @param request the request containing the book ID and quantity to add
     * @return a {@link CartResponse} representing the updated cart
     */
    @Transactional
    public CartResponse addItem(
            Long userId, AddCartItemRequest request) {

        User user = lockUser(userId);

        Book book = bookRepository.findById(request.bookId())
                .orElseThrow(() ->
                        new BookNotFoundException(request.bookId()));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new Cart(user));

        cart.addItem(book, request.quantity());

        return CartMapper.toResponse(
                cartRepository.saveAndFlush(cart));
    }

    /**
     * Updates the quantity of an item in the user's shopping cart.
     *
     * @param userId  the ID of the user whose cart is to be updated
     * @param bookId  the ID of the book to update in the cart
     * @param request the request containing the new quantity
     * @return a {@link CartResponse} representing the updated cart
     */
    @Transactional
    public CartResponse updateItem(
            Long userId,
            Long bookId,
            UpdateCartItemRequest request) {

        lockUser(userId);

        Cart cart = findCart(userId, bookId);

        cart.updateItem(bookId, request.quantity());

        return CartMapper.toResponse(cart);
    }

    /**
     * Removes an item from the user's shopping cart.
     *
     * @param userId the ID of the user whose cart is to be updated
     * @param bookId the ID of the book to remove from the cart
     */
    @Transactional
    public void removeItem(Long userId, Long bookId) {

        lockUser(userId);

        Cart cart = findCart(userId, bookId);

        cart.removeItem(bookId);
    }

    /**
     * Locks the user record for update to prevent concurrent modifications.
     *
     * @param userId the ID of the user to lock
     * @return the locked {@link User} entity
     * @throws InvalidCredentialsException if the user is not found
     */
    private User lockUser(Long userId) {

        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(InvalidCredentialsException::new);
    }

    /*
     * Finds the cart for the specified user and book.
     *
     * @param userId the ID of the user whose cart is to be found
     * @param bookId the ID of the book to find in the cart
     * @return the {@link Cart} entity containing the specified book
     * @throws CartItemNotFoundException if the cart or item is not found
     */
    private Cart findCart(Long userId, Long bookId) {

        return cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new CartItemNotFoundException(bookId));
    }
}
