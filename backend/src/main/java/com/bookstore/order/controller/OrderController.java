package com.bookstore.order.controller;

import com.bookstore.common.dto.PageResponse;
import com.bookstore.order.dto.OrderResponse;
import com.bookstore.order.service.OrderService;
import com.bookstore.security.AuthenticatedUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

import static com.bookstore.common.constant.PaginationConstants.DEFAULT_PAGE_NUMBER;
import static com.bookstore.common.constant.PaginationConstants.DEFAULT_PAGE_SIZE;
import static com.bookstore.common.constant.PaginationConstants.MAX_PAGE_SIZE;
import static com.bookstore.common.constant.PaginationConstants.MIN_PAGE_NUMBER;
import static com.bookstore.common.constant.PaginationConstants.MIN_PAGE_SIZE;

/**
 * HTTP endpoints for checking out a cart and viewing a customer's orders.
 * Every operation scopes order data to the authenticated user.
 */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private static final String ORDERS_PATH = "/api/v1/orders";

    private final OrderService orderService;

    /**
     * Creates the controller with the order workflow service.
     *
     * @param orderService service that performs order operations
     */
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Checks out the authenticated user's cart.
     *
     * @param jwt authenticated principal used to identify the customer
     * @param idempotencyKey client key that makes retries safe
     * @return created order and its resource location
     */
    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(
            @AuthenticationPrincipal Jwt jwt,

            @RequestHeader("Idempotency-Key")
            @NotBlank
            @Size(max = 100)
            String idempotencyKey) {

        OrderResponse response = orderService.checkout(
                AuthenticatedUser.getId(jwt),
                idempotencyKey);

        URI location = URI.create(
                ORDERS_PATH + "/" + response.orderId());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .location(location)
                .body(response);
    }

    /**
     * Returns a page of the authenticated user's order history, newest first.
     *
     * @param jwt authenticated principal used to identify the customer
     * @param page zero-based page index
     * @param size requested page size, from 1 to 100
     * @return page of the customer's orders
     */
    @GetMapping
    public PageResponse<OrderResponse> getOrders(
            @AuthenticationPrincipal Jwt jwt,

            @RequestParam(defaultValue = DEFAULT_PAGE_NUMBER)
            @Min(MIN_PAGE_NUMBER) int page,

            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE)
            @Min(MIN_PAGE_SIZE)
            @Max(MAX_PAGE_SIZE) int size) {

        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id"));

        return orderService.getOrders(
                AuthenticatedUser.getId(jwt),
                PageRequest.of(page, size, sort));
    }

    /**
     * Retrieves one order owned by the authenticated user.
     *
     * @param jwt authenticated principal used to identify the customer
     * @param orderId identifier of the requested order
     * @return the order and its line items
     */
    @GetMapping("/{orderId}")
    public OrderResponse getOrder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long orderId) {

        return orderService.getOrder(
                AuthenticatedUser.getId(jwt),
                orderId);
    }
}
