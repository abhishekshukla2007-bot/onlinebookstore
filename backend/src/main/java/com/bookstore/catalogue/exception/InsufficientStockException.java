package com.bookstore.catalogue.exception;

/**
 * Exception thrown when there is insufficient stock for a book.
 */
public class InsufficientStockException
        extends RuntimeException {

    public InsufficientStockException(Long bookId) {
        super("Insufficient stock for book ID: " + bookId);
    }
}