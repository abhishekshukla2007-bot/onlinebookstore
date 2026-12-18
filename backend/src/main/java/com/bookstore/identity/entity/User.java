package com.bookstore.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Persistent account data used for authentication and customer identity.
 * The password is stored only as an encoded hash.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    /**
     * Protected no-args constructor for JPA.
     */
    protected User() {
    }

    /**
     * Creates an account entity with its supplied encoded password hash.
     *
     * @param name account display name
     * @param email normalized account email address
     * @param passwordHash encoded password value; never a plaintext password
     */
    public User(String name, String email,
                String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    /**
     * Sets the creation timestamp immediately before the entity is persisted.
     */
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Returns the database identifier assigned to this account.
     *
     * @return account identifier, or {@code null} before persistence
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the account's display name.
     *
     * @return display name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the account's normalized email address.
     *
     * @return account email address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns the encoded password hash for credential verification.
     *
     * @return encoded password hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Returns when this account was created.
     *
     * @return creation timestamp, or {@code null} before persistence
     */
    public Instant getCreatedAt() {
        return createdAt;
    }
}
