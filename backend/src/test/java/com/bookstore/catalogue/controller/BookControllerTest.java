package com.bookstore.catalogue.controller;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.service.BookService;
import com.bookstore.common.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies catalogue HTTP responses, pagination, sorting, and request
 * validation.
 */
@WebMvcTest(BookController.class)
@AutoConfigureMockMvc(addFilters = false)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @Test
    void shouldReturnPaginatedBooks() throws Exception {

        // Given
        BookResponse book = new BookResponse(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert C. Martin",
                new BigDecimal("599.00"),
                10
        );

        PageResponse<BookResponse> response =
                new PageResponse<>(
                        List.of(book), 0, 10, 1L, 1
                );

        when(bookService.getAllBooks(any(Pageable.class)))
                .thenReturn(response);

        // When & Then
        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Clean Code"))
                .andExpect(jsonPath("$.content[0].price")
                        .value(599.00))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(bookService).getAllBooks(PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id")));
    }

    @Test
    void shouldPassPaginationAndSortingToService()
            throws Exception {

        Pageable pageable = PageRequest.of(
                1,
                5,
                Sort.by("title").descending()
                        .and(Sort.by("id").ascending())
        );

        PageResponse<BookResponse> response =
                new PageResponse<>(
                        List.of(), 1, 5, 0L, 0
                );

        when(bookService.getAllBooks(pageable))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/books")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "title,desc"))
                .andExpect(status().isOk());

        verify(bookService).getAllBooks(pageable);
    }

    @Test
    void shouldReturnBookById() throws Exception {

        // Given
        BookResponse book = new BookResponse(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert C. Martin",
                new BigDecimal("599.00"),
                10
        );

        when(bookService.getBookById(1L))
                .thenReturn(book);

        // When & Then
        mockMvc.perform(get("/api/v1/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Clean Code"))
                .andExpect(jsonPath("$.author")
                        .value("Robert C. Martin"))
                .andExpect(jsonPath("$.isbn")
                        .value("9780132350884"))
                .andExpect(jsonPath("$.price").value(599.00));
    }

    @Test
    void shouldReturnEmptyCatalogue() throws Exception {

        PageResponse<BookResponse> response =
                new PageResponse<>(
                        List.of(), 0, 10, 0L, 0
                );

        when(bookService.getAllBooks(any(Pageable.class)))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void shouldAcceptCustomPaginationAndSorting() throws Exception {

        Pageable pageable = PageRequest.of(
                1,
                5,
                Sort.by("title").descending()
                        .and(Sort.by("id").ascending())
        );

        PageResponse<BookResponse> response =
                new PageResponse<>(
                        List.of(), 1, 5, 0L, 0
                );

        when(bookService.getAllBooks(pageable))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/books")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "title,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5));

        verify(bookService).getAllBooks(pageable);
    }


    @Test
    void shouldReturnNotFoundWhenBookDoesNotExist()
            throws Exception {

        when(bookService.getBookById(999L))
                .thenThrow(new BookNotFoundException(999L));

        mockMvc.perform(get("/api/v1/books/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Book Not Found"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void shouldRejectInvalidBookId(String id)
            throws Exception {

        mockMvc.perform(get("/api/v1/books/{id}", id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,10",
            "0,0",
            "0,-1",
            "0,101"
    })
    void shouldRejectInvalidPagination(int page, int size)
            throws Exception {

        mockMvc.perform(get("/api/v1/books")
                        .param("page", String.valueOf(page))
                        .param("size", String.valueOf(size)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "unknown,asc",
            "title,xyz",
            "title",
            "title,asc,extra",
            "title,"
    })
    void shouldRejectInvalidSorting(String sort)
            throws Exception {

        mockMvc.perform(get("/api/v1/books")
                        .param("sort", sort))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

}
