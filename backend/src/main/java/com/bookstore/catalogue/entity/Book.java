package com.bookstore.catalogue.entity;

import com.bookstore.catalogue.exception.InsufficientStockException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/*
 * Represents a book in the catalogue.
 */
@Entity
@Table(name = "books")
public class Book {

    /** Constructs a new Book instance */
    protected Book() {
        // Required by JPA
    }
    /**
     * Constructs a new Book instance with the specified details.
     *
     * @param id     the unique identifier of the book
     * @param isbn   the International Standard Book Number of the book
     * @param title  the title of the book
     * @param author the author of the book
     * @param price  the price of the book
     */
    public Book(Long id, String isbn, String title, String author, BigDecimal price) {
        this.id = id;
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.price = price;
    }

    /**
     * Constructs a new Book instance with the specified details and available stock.
     *
     * @param id             the unique identifier of the book
     * @param isbn           the International Standard Book Number of the book
     * @param title          the title of the book
     * @param author         the author of the book
     * @param price          the price of the book
     * @param availableStock the available stock of the book
     * @throws IllegalArgumentException if {@code availableStock} is negative
     */
    public Book(Long id, String isbn, String title,
                String author, BigDecimal price,
                int availableStock) {

        this(id, isbn, title, author, price);

        if (availableStock < 0) {
            throw new IllegalArgumentException(
                    "Available stock cannot be negative");
        }

        this.availableStock = availableStock;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 13)
    private String isbn;
    @Column(nullable = false, unique = true, length = 13)
    private String title;
    @Column(nullable = false, length = 255)
    private String author;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Column(name = "available_stock", nullable = false)
    private int availableStock;

    /**
     * Initializes the {@code createdAt} and {@code updatedAt} timestamps to the current UTC instant
     * before the entity is persisted for the first time.
     */
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * Refreshes the {@code updatedAt} timestamp to the current UTC instant
     * before an existing entity is updated.
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public int getAvailableStock() {
        return availableStock;
    }

    public boolean hasSufficientStock(int quantity) {
        return quantity > 0 && availableStock >= quantity;
    }

    public void deductStock(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be positive");
        }

        if (!hasSufficientStock(quantity)) {
            throw new InsufficientStockException(id);
        }

        availableStock -= quantity;
    }
}
