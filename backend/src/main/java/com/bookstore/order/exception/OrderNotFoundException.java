package com.bookstore.order.exception;

/**
 * Indicates that the requested order does not exist for the given customer.
 */
public class OrderNotFoundException
        extends RuntimeException {

    /**
     * Creates a failure identifying the order that could not be found.
     *
     * @param orderId identifier of the missing or inaccessible order
     */
    public OrderNotFoundException(Long orderId) {
        super("Order not found with ID: " + orderId);
    }
}