package com.bookstore.identity.dto;

/**
 * Public account details returned after successful registration.
 *
 * @param id persistent identifier assigned to the account
 * @param name account display name
 * @param email normalized account email address
 */
public record RegisterResponse(
        Long id,
        String name,
        String email
) {
}
