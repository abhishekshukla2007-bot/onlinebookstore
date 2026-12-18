package com.bookstore.cart.entity;

import com.bookstore.cart.exception.CartItemNotFoundException;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.common.exception.InvalidRequestException;
import com.bookstore.identity.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Represents a shopping cart associated with a user.
 */
@Entity
@Table(name = "carts")
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @OneToMany(
            mappedBy = "cart",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<CartItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    /**
     * Protected constructor for JPA.
     */
    protected Cart() {
    }

    /**
     * Constructs a new Cart instance associated with the specified user.
     *
     * @param user the user associated with this cart
     */
    public Cart(User user) {
        this.user = user;
    }

    /**
     * Protected constructor for JPA.
     */
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Adds a book to the cart with the specified quantity.
     * If the book already exists in the cart, its quantity is updated.
     *
     * @param book     the book to add to the cart
     * @param quantity the quantity of the book to add
     * @throws IllegalArgumentException if {@code quantity} is not positive or if there is insufficient stock for the book
     */
    public void addItem(Book book, int quantity) {

        if (quantity <= 0) {
            throw new InvalidRequestException(
                    "Quantity must be positive");
        }

        Optional<CartItem> existingItem = findItem(book.getId());

        if (existingItem.isPresent()) {

            CartItem item = existingItem.get();

            int updatedQuantity;

            try {
                updatedQuantity = Math.addExact(
                        item.getQuantity(), quantity);
            } catch (ArithmeticException exception) {
                throw new InvalidRequestException(
                        "Requested quantity is too large");
            }

            item.updateQuantity(updatedQuantity);

        } else {
            items.add(new CartItem(this, book, quantity));
        }
    }

    /**
     * Replaces the quantity of an existing book in the cart.
     *
     * @param bookId identifier of the book to update
     * @param quantity new quantity to set
     * @throws CartItemNotFoundException if the book is not in the cart
     * @throws IllegalArgumentException if the quantity is invalid or exceeds
     *         available stock
     */
    public void updateItem(Long bookId, int quantity) {

        CartItem item = findItem(bookId)
                .orElseThrow(() ->
                        new CartItemNotFoundException(bookId));

        item.updateQuantity(quantity);
    }

    /**
     * Removes a book from the cart.
     *
     * @param bookId identifier of the book to remove
     * @throws CartItemNotFoundException if the book is not in the cart
     */
    public void removeItem(Long bookId) {

        CartItem item = findItem(bookId)
                .orElseThrow(() ->
                        new CartItemNotFoundException(bookId));

        items.remove(item);
    }

    /**
     * Clears all items from the cart.
     */
    public void clear() {
        items.clear();
    }

    /**
     * Checks if the cart is empty.
     *
     * @return {@code true} if the cart has no items, {@code false} otherwise
     */
    public boolean isEmpty() {
        return items.isEmpty();
    }

    /**
     * Calculates the total price of all items in the cart.
     *
     * @return the total price as a BigDecimal
     */
    public BigDecimal calculateTotal() {

        return items.stream()
                .map(CartItem::calculateSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Finds a cart line by its catalogue book identifier.
     *
     * @param bookId identifier of the book to find
     * @return matching item, or an empty result if absent
     */
    private Optional<CartItem> findItem(Long bookId) {

        return items.stream()
                .filter(item ->
                        item.getBook().getId().equals(bookId))
                .findFirst();
    }

    /**
     * Returns the identifier assigned to this cart.
     *
     * @return cart identifier, or {@code null} before persistence
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns an unmodifiable copy of the items in the cart.
     *
     * @return an unmodifiable list of {@link CartItem} entries
     */
    public List<CartItem> getItems() {
        return List.copyOf(items);
    }
}
