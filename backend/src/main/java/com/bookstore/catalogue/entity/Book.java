package com.bookstore.catalogue.entity;

import java.math.BigDecimal;

/*
 * Represents a book in the catalogue.
 */
public class Book {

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

    private Long id;
    private String isbn;
    private String title;
    private String author;
    private BigDecimal price;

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

}
