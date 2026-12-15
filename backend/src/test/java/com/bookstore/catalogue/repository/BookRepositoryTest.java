package com.bookstore.catalogue.repository;

import com.bookstore.catalogue.entity.Book;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/*
Loads only the JPA-related Spring components
 */
@DataJpaTest
@ActiveProfiles("test")
class BookRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EntityManager entityManager;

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
}
