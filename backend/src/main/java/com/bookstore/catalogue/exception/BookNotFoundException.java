package com.bookstore.catalogue.exception;

/**
 * Indicates that a requested book is not present in the catalogue.
 */
public class BookNotFoundException extends RuntimeException {

    /**
     * Constructs a new BookNotFoundException with the specified book ID.
     *
     * @param bookId the unique identifier of the book that was not found
     */
    public BookNotFoundException(Long bookId) {
        super("Book not found with ID: " + bookId);
    }
}
