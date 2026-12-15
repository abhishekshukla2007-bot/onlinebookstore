package com.bookstore.catalogue.repository;

import com.bookstore.catalogue.entity.Book;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

/**
 * Integration tests for book persistence using the JPA test slice and test profile.
 * Verifies repository lookups, database constraints, and creation audit timestamps.
 */
@DataJpaTest
@ActiveProfiles("test")
class BookRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EntityManager entityManager;

    /**
     * Verifies that a saved book can be reloaded with its persisted fields intact.
     */
    @Test
    void shouldSaveAndRetrieveBook() {

        // Given
        Book book = new Book(
                null,
                "9781234567897",
                "Test Book",
                "Test Author",
                new BigDecimal("499.00")
        );

        // When
        Book savedBook = bookRepository.saveAndFlush(book);

        entityManager.clear();

        Optional<Book> retrievedBook =
                bookRepository.findById(savedBook.getId());

        // Then
        assertThat(savedBook.getId()).isNotNull();
        assertThat(retrievedBook).isPresent();

        Book result = retrievedBook.orElseThrow();

        assertThat(result.getTitle()).isEqualTo("Test Book");
        assertThat(result.getIsbn()).isEqualTo("9781234567897");
        assertThat(result.getAuthor()).isEqualTo("Test Author");
        assertThat(result.getPrice())
                .isEqualByComparingTo(new BigDecimal("499.00"));
    }

    /**
     * Verifies that the database rejects books with duplicate ISBNs.
     */
    @Test
    void shouldRejectDuplicateIsbn() {

        Book firstBook = new Book(
                null,
                "9781234567897",
                "First Book",
                "Author One",
                new BigDecimal("499.00")
        );

        Book secondBook = new Book(
                null,
                "9781234567897",
                "Second Book",
                "Author Two",
                new BigDecimal("599.00")
        );

        bookRepository.saveAndFlush(firstBook);

        assertThatThrownBy(() ->
                bookRepository.saveAndFlush(secondBook))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Verifies that the database rejects a negative book price.
     */
    @Test
    void shouldRejectNegativePrice() {

        Book book = new Book(
                null,
                "9781234567897",
                "Test Book",
                "Test Author",
                new BigDecimal("-100.00")
        );

        assertThatThrownBy(() ->
                bookRepository.saveAndFlush(book))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Verifies that the database rejects a book without a title.
     */
    @Test
    void shouldRejectNullTitle() {

        Book book = new Book(
                null,
                "9781234567897",
                null,
                "Test Author",
                new BigDecimal("499.00")
        );

        assertThatThrownBy(() ->
                bookRepository.saveAndFlush(book))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * Verifies that looking up a nonexistent book returns an empty result.
     */
    @Test
    void shouldReturnEmptyWhenBookDoesNotExist() {

        assertThat(bookRepository.findById(Long.MAX_VALUE))
                .isEmpty();
    }

    /**
     * Verifies that both audit timestamps are populated equally on creation.
     */
    @Test
    void shouldPopulateAuditTimestampsOnCreation() {

        Book book = new Book(
                null,
                "9781234567897",
                "Test Book",
                "Test Author",
                new BigDecimal("499.00")
        );

        Book savedBook = bookRepository.saveAndFlush(book);

        entityManager.clear();

        Book result = bookRepository.findById(savedBook.getId())
                .orElseThrow();

        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();

        assertThat(result.getCreatedAt())
                .isEqualTo(result.getUpdatedAt());
    }
}
