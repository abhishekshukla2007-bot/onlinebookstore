package com.bookstore.order.repository;

import com.bookstore.order.entity.Order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Persistence queries for customer orders, including ownership-scoped reads
 * and idempotency-key lookup.
 */
public interface OrderRepository
        extends JpaRepository<Order, Long> {

    /**
     * Finds an order created for a customer's checkout idempotency key.
     *
     * @param userId customer who submitted the key
     * @param idempotencyKey checkout retry key
     * @return matching order, if one has already been created
     */
    Optional<Order> findByUserIdAndIdempotencyKey(
            Long userId,
            String idempotencyKey);

    /**
     * Finds an order only if it belongs to the specified customer.
     *
     * @param orderId order identifier
     * @param userId owning customer identifier
     * @return matching customer-owned order, if present
     */
    Optional<Order> findByIdAndUserId(
            Long orderId,
            Long userId);

    /**
     * Returns a page of orders belonging to one customer.
     *
     * @param userId customer identifier
     * @param pageable requested page and sort order
     * @return page of customer orders
     */
    Page<Order> findByUserId(
            Long userId,
            Pageable pageable);
}