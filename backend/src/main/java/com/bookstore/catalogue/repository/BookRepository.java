package com.bookstore.catalogue.repository;

import com.bookstore.catalogue.entity.Book;
import java.util.List;
import java.util.Optional;

/*
 * Repository interface for managing books in the catalogue.
 */
public interface BookRepository {
    /**
     * Retrieves all books from the repository.
     *
     * @return a list of all books
     */
    List<Book> findAll();

    /**
     * Finds a book by its unique identifier.
     *
     * @param id the unique identifier of the book
     * @return an Optional containing the found book, or empty if not found
     */
    Optional<Book> findById(Long id);
}