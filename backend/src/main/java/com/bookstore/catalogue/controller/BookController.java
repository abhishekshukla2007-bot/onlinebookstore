package com.bookstore.catalogue.controller;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.catalogue.service.BookService;
import com.bookstore.common.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public PageResponse<BookResponse> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,asc") String sort
    ) {
        String[] sortParams = sort.split(",");
        Sort sorting = Sort.by(
                Sort.Direction.fromString(sortParams[1]),
                sortParams[0]
        );
        Pageable pageable = PageRequest.of(page, size, sorting);

        return bookService.getAllBooks(pageable);
    }

    @GetMapping("/{id}")
    public BookResponse getBookById(@PathVariable Long id) {

        return bookService.getBookById(id);
    }

}
