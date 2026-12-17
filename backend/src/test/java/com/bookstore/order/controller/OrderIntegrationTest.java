package com.bookstore.order.controller;

import com.bookstore.cart.dto.AddCartItemRequest;
import com.bookstore.cart.service.CartService;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.order.repository.OrderRepository;
import com.bookstore.security.JwtService;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies order endpoints end-to-end, including checkout, idempotency,
 * authorization, stock handling, and paginated order history.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderIntegrationTest {

    private static final String ORDERS_URL = "/api/v1/orders";
    private static final String CHECKOUT_URL =
            ORDERS_URL + "/checkout";

    private static final String CART_URL = "/api/v1/cart";
    private static final String IDEMPOTENCY_HEADER =
            "Idempotency-Key";

    private static final String KEY = "checkout-test-001";
    private static final int INITIAL_STOCK = 10;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User user;
    private Long bookId;
    private String token;

    @BeforeEach
    void setUp() {

        user = createUser();
        token = jwtService.generateToken(user);

        Book book = bookRepository.saveAndFlush(
                new Book(
                        null,
                        generateIsbn(),
                        "Integration Test Book",
                        "Test Author",
                        new BigDecimal("599.00"),
                        INITIAL_STOCK));

        bookId = book.getId();
    }

    @Test
    void shouldCheckoutSuccessfully() throws Exception {

        addBook(user, 2);

        checkout(token, KEY)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.orderId").isNumber())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(1198))
                .andExpect(jsonPath("$.createdAt").exists());

        assertThat(getAvailableStock()).isEqualTo(8);

        assertThat(orderRepository
                .findByUserIdAndIdempotencyKey(user.getId(), KEY))
                .isPresent();

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void shouldReturnSameOrderForRepeatedCheckout()
            throws Exception {

        addBook(user, 2);

        long firstOrderId = checkoutAndGetId(token, KEY);
        long secondOrderId = checkoutAndGetId(token, KEY);

        assertThat(secondOrderId).isEqualTo(firstOrderId);
        assertThat(getAvailableStock()).isEqualTo(8);

        mockMvc.perform(get(ORDERS_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldNotConsumeNewCartWhenReplayingOldKey()
            throws Exception {

        addBook(user, 2);

        long firstOrderId = checkoutAndGetId(token, KEY);

        addBook(user, 3);

        long replayedOrderId = checkoutAndGetId(token, KEY);

        assertThat(replayedOrderId).isEqualTo(firstOrderId);
        assertThat(getAvailableStock()).isEqualTo(8);

        assertThat(cartService.getCart(user.getId())
                .items().getFirst().quantity()).isEqualTo(3);
    }

    @Test
    void shouldAllowSameKeyForDifferentUsers()
            throws Exception {

        User secondUser = createUser();

        String secondToken =
                jwtService.generateToken(secondUser);

        addBook(user, 2);
        addBook(secondUser, 3);

        long firstOrderId = checkoutAndGetId(token, KEY);
        long secondOrderId = checkoutAndGetId(secondToken, KEY);

        assertThat(firstOrderId).isNotEqualTo(secondOrderId);
        assertThat(getAvailableStock()).isEqualTo(5);
    }

    @Test
    void shouldRejectEmptyCart() throws Exception {

        checkout(token, KEY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Empty Cart"));

        assertThat(getAvailableStock()).isEqualTo(INITIAL_STOCK);
    }

    @Test
    void shouldRejectCheckoutWhenStockIsNoLongerAvailable()
            throws Exception {

        User secondUser = createUser();

        String secondToken =
                jwtService.generateToken(secondUser);

        addBook(user, 7);
        addBook(secondUser, 5);

        checkoutAndGetId(secondToken, KEY);

        checkout(token, KEY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Insufficient Stock"));

        assertThat(getAvailableStock()).isEqualTo(5);

        assertThat(cartService.getCart(user.getId())
                .items().getFirst().quantity()).isEqualTo(7);

        assertThat(orderRepository
                .findByUserIdAndIdempotencyKey(user.getId(), KEY))
                .isEmpty();
    }

    @Test
    void shouldRejectMissingIdempotencyKey() throws Exception {

        mockMvc.perform(post(CHECKOUT_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Missing Request Header"));
    }

    @Test
    void shouldRejectBlankIdempotencyKey() throws Exception {

        checkout(token, " ")
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectOversizedIdempotencyKey() throws Exception {

        checkout(token, "x".repeat(101))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectUnauthenticatedCheckout() throws Exception {

        mockMvc.perform(post(CHECKOUT_URL)
                        .header(IDEMPOTENCY_HEADER, KEY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedOrderHistory()
            throws Exception {

        mockMvc.perform(get(ORDERS_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInvalidJwt() throws Exception {

        mockMvc.perform(get(ORDERS_URL)
                        .header("Authorization",
                                "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRetrieveOrderDetails() throws Exception {

        addBook(user, 2);

        long orderId = checkoutAndGetId(token, KEY);

        mockMvc.perform(get(ORDERS_URL + "/" + orderId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.items[0].bookTitle")
                        .value("Integration Test Book"))
                .andExpect(jsonPath("$.items[0].unitPrice")
                        .value(599))
                .andExpect(jsonPath("$.totalAmount").value(1198));
    }

    @Test
    void shouldPreventAccessToAnotherUsersOrder()
            throws Exception {

        addBook(user, 2);

        long orderId = checkoutAndGetId(token, KEY);

        String secondToken =
                jwtService.generateToken(createUser());

        mockMvc.perform(get(ORDERS_URL + "/" + orderId)
                        .header("Authorization",
                                bearer(secondToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(ORDERS_URL)
                        .header("Authorization",
                                bearer(secondToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldReturnPaginatedOrderHistory() throws Exception {

        addBook(user, 1);
        checkoutAndGetId(token, "first-order");

        addBook(user, 1);
        long latestOrderId =
                checkoutAndGetId(token, "second-order");

        mockMvc.perform(get(ORDERS_URL)
                        .header("Authorization", bearer(token))
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].orderId")
                        .value(latestOrderId));
    }

    @Test
    void shouldRejectInvalidPagination() throws Exception {

        mockMvc.perform(get(ORDERS_URL)
                        .header("Authorization", bearer(token))
                        .param("page", "-1")
                        .param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectInvalidOrderId() throws Exception {

        mockMvc.perform(get(ORDERS_URL + "/0")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
    }

    private User createUser() {

        return userRepository.saveAndFlush(
                new User(
                        "Order Test User",
                        UUID.randomUUID() + "@example.com",
                        "unused-test-password-hash"));
    }

    private void addBook(User customer, int quantity) {

        cartService.addItem(
                customer.getId(),
                new AddCartItemRequest(bookId, quantity));
    }

    private ResultActions checkout(String accessToken, String key)
            throws Exception {

        return mockMvc.perform(post(CHECKOUT_URL)
                .header("Authorization", bearer(accessToken))
                .header(IDEMPOTENCY_HEADER, key));
    }

    private long checkoutAndGetId(String accessToken, String key)
            throws Exception {

        String response = checkout(accessToken, key)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number orderId = JsonPath.read(response, "$.orderId");

        return orderId.longValue();
    }

    private int getAvailableStock() {

        return bookRepository.findById(bookId)
                .orElseThrow()
                .getAvailableStock();
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }

    private String generateIsbn() {

        return Long.toString(
                ThreadLocalRandom.current().nextLong(
                        1_000_000_000_000L,
                        10_000_000_000_000L));
    }

    @Test
    void shouldPreserveHistoricalOrderPriceAfterBookPriceChanges()
            throws Exception {

        addBook(user, 2);

        long orderId = checkoutAndGetId(token, KEY);

        jdbcTemplate.update(
                "UPDATE books SET price = ? WHERE id = ?",
                new BigDecimal("999.00"),
                bookId);

        assertThat(bookRepository.findById(bookId)
                .orElseThrow()
                .getPrice())
                .isEqualByComparingTo("999.00");

        mockMvc.perform(get(ORDERS_URL + "/" + orderId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].unitPrice")
                        .value(599))
                .andExpect(jsonPath("$.totalAmount")
                        .value(1198));
    }
}
