package com.bookstore.cart.entity;

import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.InsufficientStockException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
/**
 * Represents an item in a shopping cart.
 */
@Entity
@Table(name = "cart_items")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private int quantity;

    /**
     * Protected constructor for JPA.
     */
    protected CartItem() {
    }

    /**
     * Constructs a new CartItem instance with the specified cart, book, and quantity.
     *
     * @param cart     the shopping cart to which this item belongs
     * @param book     the book associated with this cart item
     * @param quantity the quantity of the book in the cart
     * @throws IllegalArgumentException if {@code quantity} is not positive or if there is insufficient stock for the book
     */
    CartItem(Cart cart, Book book, int quantity) {
        this.cart = cart;
        this.book = book;
        updateQuantity(quantity);
    }

    /**
     * Updates the quantity of the book in the cart item.
     *
     * @param quantity the new quantity to set
     * @throws IllegalArgumentException if {@code quantity} is not positive or if there is insufficient stock for the book
     */
    public void updateQuantity(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be positive");
        }

        if (!book.hasSufficientStock(quantity)) {
            throw new InsufficientStockException(book.getId());
        }

        this.quantity = quantity;
    }

    /**
     * Calculates the subtotal for this cart item.
     *
     * @return the subtotal as a BigDecimal
     */
    public BigDecimal calculateSubtotal() {

        return book.getPrice()
                .multiply(BigDecimal.valueOf(quantity));
    }

    /**
     * Gets the ID of this cart item.
     *
     * @return the ID of the cart item
     */
    public Long getId() {
        return id;
    }

    /**
     * Gets the book associated with this cart item.
     *
     * @return the book
     */
    public Book getBook() {
        return book;
    }

    /**
     * Gets the quantity of the book in this cart item.
     *
     * @return the quantity
     */
    public int getQuantity() {
        return quantity;
    }
}

