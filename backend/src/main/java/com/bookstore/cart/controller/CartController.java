package com.bookstore.cart.controller;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.dto.CartResponse;
import com.bookstore.cart.dto.UpdateCartItemRequest;
import com.bookstore.cart.service.CartService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/*
 * REST controller for managing the shopping cart.
 */
@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    /**
     * The service for managing shopping cart operations.
     */
    private final CartService cartService;

    /**
     * Constructs a new CartController instance with the specified CartService.
     *
     * @param cartService the service for managing shopping cart operations
     */
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    /**
     * Retrieves the shopping cart for the authenticated user.
     *
     * @param jwt the JWT token containing the user's authentication information
     * @return a {@link CartResponse} representing the user's cart
     */
    @GetMapping
    public CartResponse getCart(
            @AuthenticationPrincipal Jwt jwt) {

        return cartService.getCart(getUserId(jwt));
    }

    /**
     * Adds an item to the shopping cart for the authenticated user.
     *
     * @param jwt the JWT token containing the user's authentication information
     * @param request the request containing the book ID and quantity to add
     * @return a {@link CartResponse} representing the updated cart
     */
    @PostMapping("/items")
    public CartResponse addItem(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AddCartItemRequest request) {

        return cartService.addItem(getUserId(jwt), request);
    }

    /**
     * Updates the quantity of an item in the shopping cart for the authenticated user.
     *
     * @param jwt the JWT token containing the user's authentication information
     * @param bookId the ID of the book to update in the cart
     * @param request the request containing the new quantity
     * @return a {@link CartResponse} representing the updated cart
     */
    @PutMapping("/items/{bookId}")
    public CartResponse updateItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long bookId,
            @Valid @RequestBody UpdateCartItemRequest request) {

        return cartService.updateItem(
                getUserId(jwt), bookId, request);
    }

    /**
     * Removes an item from the shopping cart for the authenticated user.
     *
     * @param jwt the JWT token containing the user's authentication information
     * @param bookId the ID of the book to remove from the cart
     */
    @DeleteMapping("/items/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long bookId) {

        cartService.removeItem(getUserId(jwt), bookId);
    }

    /**
     * Extracts the user ID from the JWT token.
     *
     * @param jwt the JWT token containing the user's authentication information
     * @return the user ID extracted from the JWT token
     */
    private Long getUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
