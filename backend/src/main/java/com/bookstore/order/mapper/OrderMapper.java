package com.bookstore.order.mapper;

import com.bookstore.order.dto.OrderItemResponse;
import com.bookstore.order.dto.OrderResponse;
import com.bookstore.order.entity.Order;
import com.bookstore.order.entity.OrderItem;

/**
 * Maps persisted order entities to the public order response model.
 */
public final class OrderMapper {

    /**
     * Prevents instantiation of this stateless mapping utility.
     */
    private OrderMapper() {
    }

    /**
     * Converts an order and all its line items to the API response shape.
     *
     * @param order order entity to convert
     * @return response containing the order's public details
     */
    public static OrderResponse toResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getItems().stream()
                        .map(OrderMapper::toItemResponse)
                        .toList(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getPaymentReference());
    }

    private static OrderItemResponse toItemResponse(
            OrderItem item) {

        return new OrderItemResponse(
                item.getBookId(),
                item.getBookTitle(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getSubtotal());
    }
}