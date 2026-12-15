package com.bookstore.catalogue.controller;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.service.BookService;
import com.bookstore.common.dto.PageResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
                new BigDecimal("599.00")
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
    void shouldPassPaginationAndSortingToService() throws Exception {
        when(bookService.getAllBooks(any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 2, 5, 0, 0));

        mockMvc.perform(get("/api/v1/books")
                        .param("page", "2")
                        .param("size", "5")
                        .param("sort", "title,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        verify(bookService).getAllBooks(PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "title")));
    }

    @Test
    void shouldReturnBookById() throws Exception {

        // Given
        BookResponse book = new BookResponse(
                1L,
                "9780132350884",
                "Clean Code",
                "Robert C. Martin",
                new BigDecimal("599.00")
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
                1, 5, Sort.by("title").descending()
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
}
