package com.bookstore.cart.controller;

import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises cart endpoints through the web, security, and persistence layers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartIntegrationTest {

    private static final String CART_URL = "/api/v1/cart";
    private static final String ITEMS_URL = CART_URL + "/items";

    private static final int INITIAL_STOCK = 10;
    private static final BigDecimal BOOK_PRICE =
            new BigDecimal("599.00");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private JwtService jwtService;

    private Long bookId;
    private String token;

    @BeforeEach
    void setUp() {

        token = createUserToken();

        String isbn = Long.toString(
                ThreadLocalRandom.current().nextLong(
                        1_000_000_000_000L,
                        10_000_000_000_000L));

        Book book = bookRepository.saveAndFlush(
                new Book(
                        null,
                        isbn,
                        "Integration Test Book",
                        "Test Author",
                        BOOK_PRICE,
                        INITIAL_STOCK));

        bookId = book.getId();
    }

    @Test
    void shouldReturnEmptyCart() throws Exception {

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void shouldAddBookToCart() throws Exception {

        mockMvc.perform(post(ITEMS_URL)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(bookId, 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId").isNumber())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].bookId")
                        .value(bookId.intValue()))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].subtotal").value(1198))
                .andExpect(jsonPath("$.total").value(1198));

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void shouldIncreaseQuantityWhenAddingSameBook()
            throws Exception {

        addBook(token, 2);

        mockMvc.perform(post(ITEMS_URL)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(bookId, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.total").value(2995));
    }

    @Test
    void shouldUpdateItemQuantity() throws Exception {

        addBook(token, 2);

        mockMvc.perform(put(ITEMS_URL + "/" + bookId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantity": 4
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(4))
                .andExpect(jsonPath("$.total").value(2396));

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(4));
    }

    @Test
    void shouldRemoveItemFromCart() throws Exception {

        addBook(token, 2);

        mockMvc.perform(delete(ITEMS_URL + "/" + bookId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void shouldRejectInvalidQuantity() throws Exception {

        mockMvc.perform(post(ITEMS_URL)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(bookId, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void shouldRejectUnknownBook() throws Exception {

        mockMvc.perform(post(ITEMS_URL)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(Long.MAX_VALUE, 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Book Not Found"));
    }

    @Test
    void shouldRejectInsufficientStock() throws Exception {

        mockMvc.perform(post(ITEMS_URL)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(bookId, INITIAL_STOCK + 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Insufficient Stock"));

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void shouldRejectRemovalOfMissingItem() throws Exception {

        mockMvc.perform(delete(ITEMS_URL + "/" + bookId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title")
                        .value("Cart Item Not Found"));
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {

        mockMvc.perform(get(CART_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldMaintainSeparateCartsForDifferentUsers()
            throws Exception {

        String secondUserToken = createUserToken();

        addBook(token, 2);
        addBook(secondUserToken, 5);

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(secondUserToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(5));

        mockMvc.perform(delete(ITEMS_URL + "/" + bookId)
                        .header("Authorization", bearer(secondUserToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(CART_URL)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void shouldNotDeductInventoryWhenAddingToCart()
            throws Exception {

        addBook(token, 5);

        Book book = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(book.getAvailableStock())
                .isEqualTo(INITIAL_STOCK);
    }

    private String createUserToken() {

        User user = userRepository.saveAndFlush(
                new User(
                        "Integration Test User",
                        UUID.randomUUID() + "@example.com",
                        "unused-test-password-hash"));

        return jwtService.generateToken(user);
    }

    private void addBook(String accessToken, int quantity)
            throws Exception {

        mockMvc.perform(post(ITEMS_URL)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(bookId, quantity)))
                .andExpect(status().isOk());
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }

    private String addItemJson(Long id, int quantity) {

        return """
                {
                  "bookId": %d,
                  "quantity": %d
                }
                """.formatted(id, quantity);
    }
}
