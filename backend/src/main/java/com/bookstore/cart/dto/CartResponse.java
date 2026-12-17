package com.bookstore.cart.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Represents a shopping cart.
 *
 * @param cartId the ID of the cart
 * @param items  the list of items in the cart
 * @param total  the total price of the items in the cart
 */
public record CartResponse(
        /**
         * The ID of the cart.
         */
        Long cartId,
        /**
         * The list of items in the cart.
         */
        List<CartItemResponse> items,
        /**
         * The total price of the items in the cart.
         */
        BigDecimal total
) {
}
