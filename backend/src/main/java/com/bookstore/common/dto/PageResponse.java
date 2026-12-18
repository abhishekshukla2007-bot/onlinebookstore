package com.bookstore.common.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * A page of results and its pagination metadata.
 *
 * @param <T> the type of the items in the page
 * @param content the items in the current page
 * @param page the zero-based page number
 * @param size the requested page size
 * @param totalElements the total number of matching items
 * @param totalPages the total number of pages
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    /**
     * Creates a response containing the content and metadata of a Spring Data page.
     *
     * @param <T> the type of the items in the page
     * @param page the page to convert
     * @return the corresponding page response
     */
    public static <T> PageResponse<T> from(Page<T> page) {

        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}