package com.bookstore.order.mapper;

import com.bookstore.order.dto.OrderItemResponse;
import com.bookstore.order.dto.OrderResponse;
import com.bookstore.order.entity.Order;
import com.bookstore.order.entity.OrderItem;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponse toResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getItems().stream()
                        .map(OrderMapper::toItemResponse)
                        .toList(),
                order.getTotalAmount(),
                order.getCreatedAt());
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