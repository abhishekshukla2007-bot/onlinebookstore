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

/*
 * Service class for managing books in the catalogue.
 */
@Service
@Transactional(readOnly = true)
public class BookService {

    /**
     * Constructs a new BookService instance with the specified BookRepository.
     *
     * @param bookRepository the repository for managing books
     */
    private final BookRepository bookRepository;

    /**
     * Constructs a new BookService instance with the specified BookRepository.
     *
     * @param bookRepository the repository for managing books
     */
    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    /**
     * Retrieves all books from the repository.
     *
     * @return a list of all books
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
     * @return the corresponding BookResponse DTO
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
