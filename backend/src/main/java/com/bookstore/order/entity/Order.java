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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL
    )
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    private Order(User user, String idempotencyKey) {
        this.user = Objects.requireNonNull(user);
        this.idempotencyKey =
                Objects.requireNonNull(idempotencyKey);
        this.status = OrderStatus.CONFIRMED;
        this.totalAmount = BigDecimal.ZERO;
    }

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

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }
}
