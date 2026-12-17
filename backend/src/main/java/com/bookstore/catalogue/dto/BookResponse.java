package com.bookstore.catalogue.dto;

import java.math.BigDecimal;

/**
 * Public catalogue details for a book, including its currently available
 * stock.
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
    public BookResponse(Long id, String isbn, String title, String author,
                        BigDecimal price, int availableStock) {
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

    /**
     * Returns the book identifier.
     *
     * @return book identifier
     */
    public Long id() {
        return id;
    }

    /**
     * Returns the book's ISBN.
     *
     * @return ISBN
     */
    public String isbn() {
        return isbn;
    }

    /**
     * Returns the book title.
     *
     * @return title
     */
    public String title() {
        return title;
    }

    /**
     * Returns the book author.
     *
     * @return author
     */
    public String author() {
        return author;
    }

    /**
     * Returns the current catalogue price.
     *
     * @return book price
     */
    public BigDecimal price() {
        return price;
    }

    /**
     * Returns the book identifier.
     *
     * @return book identifier
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the book's ISBN.
     *
     * @return ISBN
     */
    public String getIsbn() {
        return isbn;
    }

    /**
     * Returns the book title.
     *
     * @return title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the book author.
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
     * Returns the number of copies currently available.
     *
     * @return available stock count
     */
    public int getAvailableStock() {
        return availableStock;
    }

    /**
     * Updates the available-stock value in this response object.
     *
     * @param availableStock updated available quantity
     */
    public void setAvailableStock(int availableStock) {
        this.availableStock = availableStock;
    }
}
