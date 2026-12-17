package com.bookstore.cart.repository;

import com.bookstore.cart.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository interface for managing Cart entities.
 * Provides methods to perform CRUD operations on the Cart entity.
 */
public interface CartRepository
        extends JpaRepository<Cart, Long> {

    /**
     * Finds a cart by the associated user's ID.
     *
     * @param userId the ID of the user whose cart is to be retrieved
     * @return an Optional containing the Cart if found, or empty if not found
     */
    Optional<Cart> findByUserId(Long userId);
}
