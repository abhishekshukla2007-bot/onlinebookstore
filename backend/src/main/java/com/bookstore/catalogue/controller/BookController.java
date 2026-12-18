
package com.bookstore.catalogue.controller;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.service.BookService;
import com.bookstore.common.dto.PageResponse;
import com.bookstore.common.exception.InvalidRequestException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

import static com.bookstore.common.constant.PaginationConstants.DEFAULT_PAGE_NUMBER;
import static com.bookstore.common.constant.PaginationConstants.DEFAULT_PAGE_SIZE;
import static com.bookstore.common.constant.PaginationConstants.MAX_PAGE_SIZE;
import static com.bookstore.common.constant.PaginationConstants.MIN_PAGE_NUMBER;
import static com.bookstore.common.constant.PaginationConstants.MIN_PAGE_SIZE;

/**
 * Provides public, paginated access to the bookstore catalogue.
 */
@RestController
@RequestMapping("/api/v1/books")
public class BookController {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("id", "title", "author", "price", "isbn");

    private final BookService bookService;

    /**
     * Creates the controller with the catalogue service.
     *
     * @param bookService service that retrieves catalogue data
     */
    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    /**
     * Returns a page of books using validated pagination and sorting options.
     *
     * @param page zero-based page index
     * @param size requested page size, from 1 to 100
     * @param sort comma-separated field and direction, such as {@code title,asc}
     * @return requested catalogue page and pagination metadata
     * @throws InvalidRequestException if the sorting field or direction is
     *         unsupported or malformed
     */
    @GetMapping
    public PageResponse<BookResponse> getAllBooks(

            @RequestParam(defaultValue = DEFAULT_PAGE_NUMBER)
            @Min(MIN_PAGE_NUMBER) int page,

            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE)
            @Min(MIN_PAGE_SIZE)
            @Max(MAX_PAGE_SIZE) int size,

            @RequestParam(defaultValue = "id,asc") String sort) {

        Pageable pageable = PageRequest.of(
                page, size, parseSort(sort));

        return bookService.getAllBooks(pageable);
    }

    /**
     * Retrieves a book by its identifier.
     *
     * @param id positive catalogue identifier
     * @return the requested book's public details
     */
    @GetMapping("/{id}")
    public BookResponse getBookById(
            @PathVariable @Positive Long id) {

        return bookService.getBookById(id);
    }

    private Sort parseSort(String sort) {

        String[] parts = sort.split(",", -1);

        if (parts.length != 2) {
            throw new InvalidRequestException(
                    "Sort must follow field,direction format");
        }

        String field = parts[0].trim();
        String direction = parts[1].trim();

        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new InvalidRequestException(
                    "Unsupported sorting field");
        }

        if (!direction.equalsIgnoreCase("asc")
                && !direction.equalsIgnoreCase("desc")) {

            throw new InvalidRequestException(
                    "Sort direction must be asc or desc");
        }

        Sort sorting = Sort.by(
                Sort.Direction.fromString(direction), field);

        // Ensure deterministic ordering across pages
        if (!field.equals("id")) {
            sorting = sorting.and(Sort.by("id").ascending());
        }

        return sorting;
    }
}
