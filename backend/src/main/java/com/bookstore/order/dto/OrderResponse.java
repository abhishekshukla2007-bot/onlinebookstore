package com.bookstore.order.dto;

import com.bookstore.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Public representation of a customer's order and its line items.
 *
 * @param orderId persistent order identifier
 * @param status current order status
 * @param items immutable snapshot of the books and quantities purchased
 * @param totalAmount total charged for all items
 * @param createdAt time the order was created
 * @param paymentReference recorded payment reference, or {@code null} when
 *        none was recorded
 */
public record OrderResponse(
        Long orderId,
        OrderStatus status,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        Instant createdAt,
        String paymentReference
) {
}