package com.bookstore.catalogue.exception;
/*
 * Exception thrown when a book is not found in the catalogue.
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
