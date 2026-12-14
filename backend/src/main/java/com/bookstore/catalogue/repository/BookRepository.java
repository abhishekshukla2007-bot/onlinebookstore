package com.bookstore.catalogue.repository;

import com.bookstore.catalogue.entity.Book;
import java.util.List;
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
}