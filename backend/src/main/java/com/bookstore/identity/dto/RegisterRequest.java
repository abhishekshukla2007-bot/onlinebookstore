package com.bookstore.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Account details supplied when creating a bookstore customer account.
 *
 * @param name display name for the new account
 * @param email email address used as the account's unique login identifier
 * @param password plaintext password to be securely encoded before storage
 */
public record RegisterRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String password
) {
}