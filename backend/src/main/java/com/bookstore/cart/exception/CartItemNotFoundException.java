package com.bookstore.cart.exception;

/**
 * Exception thrown when a cart item is not found in the cart.
 */
public class CartItemNotFoundException
        extends RuntimeException {
    /**
     * Constructs a new CartItemNotFoundException with a message indicating
     * that the specified book ID is not present in the cart.
     *
     * @param bookId the ID of the book that was not found in the cart
     */
    public CartItemNotFoundException(Long bookId) {
        super("Book ID " + bookId + " is not present in the cart");
    }
}
