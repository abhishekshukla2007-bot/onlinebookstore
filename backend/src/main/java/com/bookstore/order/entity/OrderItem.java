package com.bookstore.order.entity;

import com.bookstore.catalogue.entity.Book;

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
 * A purchased book line with title and price values captured at checkout,
 * independent of later catalogue changes.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "book_id", nullable = false)
    private Long bookId;

    @Column(name = "book_title", nullable = false)
    private String bookTitle;

    @Column(name = "unit_price", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    /**
     * Protected no-args constructor for JPA.
     */
    protected OrderItem() {
    }

    /**
     * Creates an order line using the book's current details as a snapshot.
     *
     * @param order order to which this line belongs
     * @param book book whose identifying and price details are captured
     * @param quantity number of copies purchased
     * @throws IllegalArgumentException if quantity is not positive
     */
    public OrderItem(Order order, Book book, int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be positive");
        }

        this.order = order;
        this.bookId = book.getId();
        this.bookTitle = book.getTitle();
        this.unitPrice = book.getPrice();
        this.quantity = quantity;
        this.subtotal = unitPrice.multiply(
                BigDecimal.valueOf(quantity));
    }

    /**
     * Returns the identifier of the book represented by this line.
     *
     * @return book identifier
     */
    public Long getBookId() {
        return bookId;
    }

    /**
     * Returns the title of the book associated with this order item.
     *
     * @return the title of the book
     */
    public String getBookTitle() {
        return bookTitle;
    }

    /**
     * Returns the unit price of the book associated with this order item.
     *
     * @return the unit price of the book
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Returns the quantity of the book in this order item.
     *
     * @return the quantity of the book
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Returns the subtotal amount for this order item.
     *
     * @return the subtotal amount
     */
    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
