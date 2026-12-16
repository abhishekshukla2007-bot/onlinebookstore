package com.bookstore.identity.dto;

/**
 * Bearer token details returned after successful authentication.
 *
 * @param accessToken signed JWT used to authorize subsequent requests
 * @param tokenType authorization scheme for the token
 * @param expiresIn token lifetime in seconds
 */
public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}