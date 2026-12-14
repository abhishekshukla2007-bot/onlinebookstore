package com.bookstore.service;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.catalogue.exception.BookNotFoundException;

import com.bookstore.catalogue.service.BookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void shouldReturnAllAvailableBooks() {

        // Given
        Book book = new Book(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert C. Martin",
                new BigDecimal("599.00")
        );

        when(bookRepository.findAll())
                .thenReturn(List.of(book));

        // When
        List<BookResponse> books = bookService.getAllBooks();

        // Then
        assertThat(books).hasSize(1);

        BookResponse response = books.get(0);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.isbn()).isEqualTo("9780132350884");
        assertThat(response.title()).isEqualTo("Clean Code");
        assertThat(response.author()).isEqualTo("Robert C. Martin");
        assertThat(response.price()).isEqualByComparingTo("599.00");
        verify(bookRepository).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoBooksAvailable() {

        // Given
        when(bookRepository.findAll())
                .thenReturn(List.of());

        // When
        List<BookResponse> books = bookService.getAllBooks();

        // Then
        assertThat(books).isNotNull().isEmpty();

        verify(bookRepository).findAll();
    }

    @Test
    void shouldReturnBookWhenIdExists() {

        // Given
        Long bookId = 1L;

        Book book = new Book(
                bookId,
                "9780132350884",
                "Clean Code",
                "Robert C. Martin",
                new BigDecimal("599.00")
        );

        when(bookRepository.findById(bookId))
                .thenReturn(Optional.of(book));

        // When
        BookResponse response = bookService.getBookById(bookId);

        // Then
        assertThat(response.id()).isEqualTo(bookId);
        assertThat(response.title()).isEqualTo("Clean Code");
        assertThat(response.isbn()).isEqualTo("9780132350884");
        assertThat(response.author()).isEqualTo("Robert C. Martin");
        assertThat(response.price())
                .isEqualByComparingTo(new BigDecimal("599.00"));

        verify(bookRepository).findById(bookId);
    }

    @Test
    void shouldThrowExceptionWhenBookNotFound() {

        // Given
        Long bookId = 999L;

        when(bookRepository.findById(bookId))
                .thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookService.getBookById(bookId))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessage("Book not found with ID: 999");

        verify(bookRepository).findById(bookId);
    }


}
