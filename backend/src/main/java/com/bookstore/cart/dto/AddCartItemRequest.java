package com.bookstore.cart.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Represents a request to add an item to the shopping cart.
 *
 * @param bookId   the ID of the book to add
 * @param quantity the quantity of the book to add
 */
public record AddCartItemRequest(

        /**
         * The ID of the book to add to the cart.
         * Must be a positive number and cannot be null.
         */
        @NotNull
        @Positive
        Long bookId,

        /**
         * The quantity of the book to add to the cart.
         * Must be a positive number and cannot be null.
         */
        @NotNull
        @Positive
        Integer quantity
) {
}
