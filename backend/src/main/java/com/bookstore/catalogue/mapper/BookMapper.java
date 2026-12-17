package com.bookstore.catalogue.mapper;

import com.bookstore.catalogue.dto.BookResponse;
import com.bookstore.catalogue.entity.Book;

/*
 * Mapper class for converting between Book entities and BookResponse DTOs.
 */
public final class BookMapper {

    /**
     * Private constructor to prevent instantiation of the BookMapper class.
     */
    private BookMapper() {
    }

    /**
     * Converts a Book entity to a BookResponse DTO.
     *
     * @param book the Book entity to convert
     * @return the corresponding BookResponse DTO
     */
    public static BookResponse toResponse(Book book) {
        return new BookResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthor(),
                book.getPrice(),
                book.getAvailableStock()
        );
    }
}
