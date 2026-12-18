package com.bookstore.order.entity;

import com.bookstore.cart.entity.Cart;
import com.bookstore.cart.entity.CartItem;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.identity.entity.User;
import com.bookstore.order.exception.EmptyCartException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A confirmed purchase belonging to a customer, including immutable
 * price-snapshot line items and the key used to make checkout retries safe.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "idempotency_key", nullable = false,
            length = 100)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL
    )
    private List<OrderItem> items = new ArrayList<>();

    /**
     * Protected no-args constructor for JPA.
     */
    protected Order() {
    }

    private Order(User user, String idempotencyKey) {
        this.user = Objects.requireNonNull(user);
        this.idempotencyKey =
                Objects.requireNonNull(idempotencyKey);
        this.status = OrderStatus.CONFIRMED;
        this.totalAmount = BigDecimal.ZERO;
    }

    /**
     * Builds a confirmed order from a non-empty cart and the corresponding
     * books already locked for checkout.
     *
     * @param user customer placing the order
     * @param cart customer's cart to snapshot
     * @param lockedBooks books locked for update, indexed by book identifier
     * @param idempotencyKey key identifying this checkout attempt
     * @return new confirmed order with calculated line items and total
     * @throws EmptyCartException if the cart contains no items
     * @throws NullPointerException if a cart book is missing from lockedBooks
     */
    public static Order fromCart(
            User user,
            Cart cart,
            Map<Long, Book> lockedBooks,
            String idempotencyKey) {

        if (cart.isEmpty()) {
            throw new EmptyCartException();
        }

        Order order = new Order(user, idempotencyKey);

        for (CartItem cartItem : cart.getItems()) {

            Long bookId = cartItem.getBook().getId();

            Book book = Objects.requireNonNull(
                    lockedBooks.get(bookId),
                    "Missing locked book: " + bookId);

            order.addItem(book, cartItem.getQuantity());
        }

        return order;
    }

    private void addItem(Book book, int quantity) {

        OrderItem item = new OrderItem(
                this, book, quantity);

        items.add(item);

        totalAmount = totalAmount.add(item.getSubtotal());
    }

    /**
     * Sets the creation timestamp immediately before persistence.
     */
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Returns the identifier assigned to this order.
     *
     * @return persistent order identifier, or {@code null} before persistence
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns this order's lifecycle status.
     *
     * @return order status
     */
    public OrderStatus getStatus() {
        return status;
    }

    /**
     * Returns the sum of all line-item subtotals.
     *
     * @return order total
     */
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    /**
     * Returns the client-provided key used to deduplicate checkout retries.
     *
     * @return idempotency key
     */
    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    /**
     * Returns when the order was created.
     *
     * @return creation timestamp, or {@code null} before persistence
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns an unmodifiable snapshot of this order's line items.
     *
     * @return order line items
     */
    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }

    /**
     * Returns the reference recorded for the order's payment.
     *
     * @return payment reference, or {@code null} if none was recorded
     */
    public String getPaymentReference() {
        return paymentReference;
    }

    /**
     * Records the successful payment reference for this order.
     *
     * @param reference nonblank reference returned by the payment strategy
     * @throws IllegalArgumentException if the reference is null or blank
     * @throws IllegalStateException if payment was already recorded
     */
    public void recordPayment(String reference) {

        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException(
                    "Payment reference must not be blank");
        }

        if (paymentReference != null) {
            throw new IllegalStateException(
                    "Payment has already been recorded");
        }

        this.paymentReference = reference;
    }
}
