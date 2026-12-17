package com.bookstore.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long bookId,
        String bookTitle,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal subtotal
) {
}