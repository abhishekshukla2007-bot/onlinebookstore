package com.bookstore.cart.dto;

import java.math.BigDecimal;

/**
 * Represents an item in the shopping cart.
 *
 * @param bookId   the ID of the book
 * @param title    the title of the book
 * @param unitPrice the price per unit of the book
 * @param quantity the quantity of the book in the cart
 * @param subtotal the subtotal price for the quantity of the book
 */
public record CartItemResponse(
        /**
         * The ID of the book in the cart.
         */
        Long bookId,
        /**
         * The title of the book in the cart.
         */
        String title,
        /**
         * The price per unit of the book in the cart.
         */
        BigDecimal unitPrice,
        /**
         * The quantity of the book in the cart.
         */
        int quantity,
        /**
         * The subtotal price for the quantity of the book in the cart.
         */
        BigDecimal subtotal
) {
}