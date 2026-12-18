package com.bookstore.catalogue.entity;

import com.bookstore.catalogue.exception.InsufficientStockException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Catalogue entity containing a book's identifying details, price, inventory,
 * and audit timestamps.
 */
@Entity
@Table(name = "books")
public class Book {

    /**
     * Creates an empty entity instance for JPA.
     */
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
    @Column(nullable = false, length = 255)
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
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);;
        createdAt = now;
        updatedAt = now;
    }

    /**
     * Refreshes the {@code updatedAt} timestamp to the current UTC instant
     * before an existing entity is updated.
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);;
    }

    /**
     * Returns the database identifier assigned to this book.
     *
     * @return book identifier, or {@code null} before persistence
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the book's International Standard Book Number.
     *
     * @return book ISBN
     */
    public String getIsbn() {
        return isbn;
    }

    /**
     * Returns the catalogue title.
     *
     * @return book title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the book's author.
     *
     * @return author
     */
    public String getAuthor() {
        return author;
    }

    /**
     * Returns the current catalogue price.
     *
     * @return book price
     */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * Returns the time of the most recent persistence update.
     *
     * @return update timestamp
     */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Sets the update timestamp.
     *
     * @param updatedAt timestamp to assign
     */
    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Returns the time this book was first persisted.
     *
     * @return creation timestamp
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets the creation timestamp.
     *
     * @param createdAt timestamp to assign
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Returns the number of copies currently available for purchase.
     *
     * @return available stock count
     */
    public int getAvailableStock() {
        return availableStock;
    }

    /**
     * Checks whether a positive quantity can be supplied from current stock.
     *
     * @param quantity requested number of copies
     * @return {@code true} if the quantity is positive and in stock
     */
    public boolean hasSufficientStock(int quantity) {
        return quantity > 0 && availableStock >= quantity;
    }

    /**
     * Removes the requested quantity from available stock.
     *
     * @param quantity number of copies to deduct
     * @throws IllegalArgumentException if the quantity is not positive
     * @throws InsufficientStockException if available stock is too low
     */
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
