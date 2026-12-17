package com.bookstore.catalogue.service;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.mapper.BookMapper;
import com.bookstore.catalogue.repository.BookRepository;

import com.bookstore.common.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Provides read-only catalogue lookup and pagination operations.
 */
@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;

    /**
     * Creates the service with its catalogue persistence dependency.
     *
     * @param bookRepository repository used to retrieve books
     */
    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    /**
     * Retrieves every book in the catalogue.
     *
     * @return all catalogue books as response objects
     */
    public List<BookResponse> getAllBooks() {
        return bookRepository.findAll()
                .stream()
                .map(BookMapper::toResponse)
                .toList();
    }

    /**
     * Retrieves a book by its unique identifier.
     *
     * @param bookId the unique identifier of the book
     * @return the corresponding book response
     * @throws BookNotFoundException if no book has the requested identifier
     */
    public BookResponse getBookById(Long bookId) {
        return bookRepository.findById(bookId)
                .map(BookMapper::toResponse)
                .orElseThrow(() -> new BookNotFoundException(bookId));
    }


    /**
     * Retrieves a page of books using the requested pagination and sorting.
     *
     * @param pageable the pagination and sorting criteria
     * @return the book responses and pagination metadata
     */
    public PageResponse<BookResponse> getAllBooks(Pageable pageable) {

        Page<BookResponse> bookPage = bookRepository
                .findAll(pageable)
                .map(BookMapper::toResponse);

        return PageResponse.from(bookPage);
    }
}
