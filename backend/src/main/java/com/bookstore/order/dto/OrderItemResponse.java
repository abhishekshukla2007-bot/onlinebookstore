package com.bookstore.order.dto;

import java.math.BigDecimal;

/**
 * Public representation of one purchased book and its price snapshot.
 *
 * @param bookId identifier of the purchased book
 * @param bookTitle title captured when the order was created
 * @param unitPrice per-copy price captured when the order was created
 * @param quantity number of copies purchased
 * @param subtotal unit price multiplied by quantity
 */
public record OrderItemResponse(
        Long bookId,
        String bookTitle,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal subtotal
) {
}