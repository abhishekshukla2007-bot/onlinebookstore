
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
import com.bookstore.catalogue.exception.InsufficientStockException;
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

    /**
     * Adds a book to the customer's cart, creating the cart if necessary.
     *
     * @param userId identifier of the customer whose cart is updated
     * @param request book identifier and quantity to add
     * @return the updated cart representation
     * @throws InvalidCredentialsException if the customer does not exist
     * @throws BookNotFoundException if the requested book does not exist
     * @throws InsufficientStockException if requested quantity exceeds stock
     */
    @Transactional
    public CartResponse addItem(
            Long userId, AddCartItemRequest request) {
        // Lock the user row to serialize cart mutations and prevent
        // concurrent creation of multiple carts for the same user.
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

    /**
     * Finds the customer's cart containing the requested book.
     *
     * @param userId identifier of the customer whose cart is searched
     * @param bookId identifier of the required cart item
     * @return cart containing the item
     * @throws CartItemNotFoundException if the cart does not contain the item
     */
    private Cart findCart(Long userId, Long bookId) {

        return cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new CartItemNotFoundException(bookId));
    }
}
