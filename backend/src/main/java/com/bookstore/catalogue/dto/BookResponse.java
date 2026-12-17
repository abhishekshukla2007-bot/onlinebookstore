package com.bookstore.catalogue.dto;

import java.math.BigDecimal;

/*
 * Data Transfer Object (DTO) representing a book response.
 */
public class BookResponse {

    /**
     * Constructs a new BookResponse instance with the specified details.
     *
     * @param id     the unique identifier of the book
     * @param isbn   the International Standard Book Number of the book
     * @param title  the title of the book
     * @param author the author of the book
     * @param price  the price of the book
     * @param availableStock the available stock of the book
     */
    public BookResponse(Long id, String isbn, String title, String author, BigDecimal price , int availableStock) {
        this.id = id;
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.price = price;
        this.availableStock = availableStock;
    }

    private Long id;
    private String isbn;
    private String title;
    private String author;
    private BigDecimal price;
    private int availableStock;

    public Long id() {
        return id;
    }

    public String isbn() {
        return isbn;
    }

    public String title() {
        return title;
    }

    public String author() {
        return author;
    }

    public BigDecimal price() {
        return price;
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

    public int getAvailableStock() {
        return availableStock;
    }

    public void setAvailableStock(int availableStock) {
        this.availableStock = availableStock;
    }
}
