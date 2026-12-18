package com.bookstore.order;

import com.bookstore.payment.model.PaymentResult;
import com.bookstore.payment.strategy.PaymentStrategy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises payment outcomes during checkout, including persistence,
 * rollback, idempotent replay, and retry after failure.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentCheckoutIntegrationTest {

    private static final String PAYMENT_REFERENCE =
            "SIM-INTEGRATION-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PaymentStrategy paymentStrategy;

    // Add the following tests and helper methods here.
    private Long createBook() {

        String isbn = String.format(
                "%013d",
                java.util.concurrent.ThreadLocalRandom.current()
                        .nextLong(1_000_000_000_000L,
                                10_000_000_000_000L)
        );

        jdbcTemplate.update("""
            INSERT INTO books
            (isbn, title, author, price, available_stock,
             created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP,
                    CURRENT_TIMESTAMP)
            """,
                isbn,
                "Payment Test Book",
                "Test Author",
                new BigDecimal("500.00"),
                10
        );

        return jdbcTemplate.queryForObject(
                "SELECT id FROM books WHERE isbn = ?",
                Long.class,
                isbn
        );
    }

    private String registerAndLogin() throws Exception {

        String email = UUID.randomUUID() + "@example.com";

        String registrationRequest = """
            {
                "name": "Payment Test User",
                "email": "%s",
                "password": "Password123"
            }
            """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationRequest))
                .andExpect(status().isCreated());

        String loginRequest = """
            {
                "email": "%s",
                "password": "Password123"
            }
            """.formatted(email);

        String response = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response)
                .get("accessToken")
                .asText();
    }

    private void addToCart(
            String token, Long bookId, int quantity)
            throws Exception {

        String request = """
            {
                "bookId": %d,
                "quantity": %d
            }
            """.formatted(bookId, quantity);

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());
    }

    private ResultActions checkout(
            String token, String idempotencyKey)
            throws Exception {

        return mockMvc.perform(
                post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", idempotencyKey)
        );
    }

    private Integer getAvailableStock(Long bookId) {

        return jdbcTemplate.queryForObject(
                "SELECT available_stock FROM books WHERE id = ?",
                Integer.class,
                bookId
        );
    }

    private Integer countOrders(String idempotencyKey) {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE idempotency_key = ?",
                Integer.class,
                idempotencyKey
        );
    }

    @Test
    void shouldPersistPaymentReferenceAfterSuccessfulCheckout()
            throws Exception {

        Long bookId = createBook();
        String token = registerAndLogin();
        String key = UUID.randomUUID().toString();

        addToCart(token, bookId, 2);

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(new PaymentResult(
                        true, PAYMENT_REFERENCE));

        checkout(token, key)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(1000.00))
                .andExpect(jsonPath("$.paymentReference")
                        .value(PAYMENT_REFERENCE));

        String storedReference = jdbcTemplate.queryForObject(
                """
                SELECT payment_reference FROM orders
                WHERE idempotency_key = ?
                """,
                String.class,
                key
        );

        assertThat(storedReference).isEqualTo(PAYMENT_REFERENCE);
        assertThat(getAvailableStock(bookId)).isEqualTo(8);
        assertThat(countOrders(key)).isEqualTo(1);

        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].paymentReference")
                        .value(PAYMENT_REFERENCE));

        verify(paymentStrategy)
                .processPayment(new BigDecimal("1000.00"));
    }

    @Test
    void shouldPreserveCartAndInventoryWhenPaymentFails()
            throws Exception {

        Long bookId = createBook();
        String token = registerAndLogin();
        String key = UUID.randomUUID().toString();

        addToCart(token, bookId, 2);

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(new PaymentResult(false, null));

        checkout(token, key)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Payment Failed"));

        assertThat(getAvailableStock(bookId)).isEqualTo(10);
        assertThat(countOrders(key)).isZero();

        mockMvc.perform(get("/api/v1/cart")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].bookId").value(bookId))
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        verify(paymentStrategy, times(1))
                .processPayment(any(BigDecimal.class));
    }

    @Test
    void shouldNotProcessPaymentAgainForIdempotentReplay()
            throws Exception {

        Long bookId = createBook();
        String token = registerAndLogin();
        String key = UUID.randomUUID().toString();

        addToCart(token, bookId, 2);

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(new PaymentResult(
                        true, PAYMENT_REFERENCE));

        String firstResponse = checkout(token, key)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String secondResponse = checkout(token, key)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(objectMapper.readTree(secondResponse))
                .isEqualTo(objectMapper.readTree(firstResponse));

        assertThat(countOrders(key)).isEqualTo(1);
        assertThat(getAvailableStock(bookId)).isEqualTo(8);

        verify(paymentStrategy, times(1))
                .processPayment(any(BigDecimal.class));
    }

    @Test
    void shouldAllowRetryAfterPaymentFailure()
            throws Exception {

        Long bookId = createBook();
        String token = registerAndLogin();
        String key = UUID.randomUUID().toString();

        addToCart(token, bookId, 2);

        when(paymentStrategy.processPayment(any(BigDecimal.class)))
                .thenReturn(
                        new PaymentResult(false, null),
                        new PaymentResult(true, PAYMENT_REFERENCE)
                );

        checkout(token, key)
                .andExpect(status().isConflict());

        assertThat(countOrders(key)).isZero();
        assertThat(getAvailableStock(bookId)).isEqualTo(10);

        checkout(token, key)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentReference")
                        .value(PAYMENT_REFERENCE));

        assertThat(countOrders(key)).isEqualTo(1);
        assertThat(getAvailableStock(bookId)).isEqualTo(8);

        mockMvc.perform(get("/api/v1/cart")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));

        verify(paymentStrategy, times(2))
                .processPayment(any(BigDecimal.class));
    }

}
