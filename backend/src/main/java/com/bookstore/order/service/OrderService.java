package com.bookstore.order.service;

import com.bookstore.cart.entity.Cart;
import com.bookstore.cart.entity.CartItem;
import com.bookstore.cart.repository.CartRepository;
import com.bookstore.catalogue.entity.Book;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.exception.InsufficientStockException;
import com.bookstore.catalogue.repository.BookRepository;
import com.bookstore.common.dto.PageResponse;
import com.bookstore.common.exception.InvalidRequestException;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.exception.InvalidCredentialsException;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.order.dto.OrderResponse;
import com.bookstore.order.entity.Order;
import com.bookstore.order.exception.EmptyCartException;
import com.bookstore.order.exception.OrderNotFoundException;
import com.bookstore.order.mapper.OrderMapper;
import com.bookstore.order.repository.OrderRepository;
import com.bookstore.payment.exception.PaymentFailedException;
import com.bookstore.payment.model.PaymentResult;
import com.bookstore.payment.strategy.PaymentStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Coordinates transactional checkout, inventory updates, and customer-scoped
 * order history and detail retrieval.
 */
@Service
public class OrderService {

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 100;

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final PaymentStrategy paymentStrategy;

    private static final Logger log =
            LoggerFactory.getLogger(OrderService.class);

    /**
     * Creates the service with repositories required to coordinate order,
     * cart, inventory, and customer state.
     *
     * @param orderRepository order persistence operations
     * @param cartRepository customer cart lookup
     * @param bookRepository catalogue lookup and inventory locking
     * @param userRepository customer lookup and checkout locking
     * @param paymentStrategy payment processing for new orders
     */
    public OrderService(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            BookRepository bookRepository,
            UserRepository userRepository,
            PaymentStrategy paymentStrategy) {

        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.paymentStrategy = paymentStrategy;
    }

    /**
     * Converts the customer's current cart into an order in one transaction.
     * A repeated key for the same customer returns the original order without
     * consuming the cart or inventory again.
     *
     * @param userId customer placing the order
     * @param idempotencyKey key used to make retries safe
     * @return created order, or the existing order for a repeated key
     * @throws InvalidRequestException if the key is blank or too long
     * @throws InvalidCredentialsException if the customer does not exist
     * @throws EmptyCartException if there are no cart items to purchase
     * @throws BookNotFoundException if a cart book no longer exists
     * @throws InsufficientStockException if any requested quantity is
     *         unavailable
     * @throws PaymentFailedException if payment is unsuccessful or its
     *         reference is missing or blank
     */
    @Transactional
    public OrderResponse checkout(
            Long userId, String idempotencyKey) {

        validateIdempotencyKey(idempotencyKey);
        // Serialize checkout and cart mutations for the same user,
        // including requests handled by different application instances.
        User user = lockUser(userId);

        // Check idempotency before validating the cart because a
        // successful previous checkout would have cleared the cart.
        Optional<Order> existingOrder =
                orderRepository.findByUserIdAndIdempotencyKey(
                        userId, idempotencyKey);

        if (existingOrder.isPresent()) {
            log.debug("Idempotent checkout replay: userId={}, orderId={}",
                    userId, existingOrder.get().getId());
            return OrderMapper.toResponse(existingOrder.get());
        }
        // Existing cart validation logic follows...
        Cart cart = findNonEmptyCart(userId);

        Map<Long, Book> lockedBooks = lockBooks(cart);

        validateStock(cart, lockedBooks);

        Order order = Order.fromCart(
                user, cart, lockedBooks, idempotencyKey);

        String paymentReference =
                processPayment(order.getTotalAmount());

        order.recordPayment(paymentReference);

        log.debug(
                "Simulated payment successful: userId={}, reference={}",
                userId,
                paymentReference
        );

        deductStock(cart, lockedBooks);

        Order savedOrder = orderRepository.saveAndFlush(order);

        cart.clear();

        log.info("Checkout operations completed: orderId={}, userId={}",
                savedOrder.getId(), userId);
        return OrderMapper.toResponse(savedOrder);
    }

    /**
     * Retrieves one page of orders belonging to the specified customer.
     *
     * @param userId customer whose order history is requested
     * @param pageable page number, size, and sorting configuration
     * @return requested page of order responses
     */
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getOrders(
            Long userId, Pageable pageable) {

        return PageResponse.from(
                orderRepository.findByUserId(userId, pageable)
                        .map(OrderMapper::toResponse));
    }

    /**
     * Retrieves an order only when it belongs to the specified customer.
     *
     * @param userId customer requesting the order
     * @param orderId identifier of the requested order
     * @return matching order response
     * @throws OrderNotFoundException if no such customer-owned order exists
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrder(
            Long userId, Long orderId) {

        return orderRepository
                .findByIdAndUserId(orderId, userId)
                .map(OrderMapper::toResponse)
                .orElseThrow(() ->
                        new OrderNotFoundException(orderId));
    }

    /**
     * Locks the customer row for update to serialize checkout and cart
     * mutations for the same user, including requests handled by different
     * application instances.
     *
     * @param userId identifier of the customer to lock
     * @return locked customer entity
     * @throws InvalidCredentialsException if the customer does not exist
     */
    private User lockUser(Long userId) {

        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(InvalidCredentialsException::new);
    }

    /**
     * Finds the customer's cart and ensures it is not empty.
     *
     * @param userId identifier of the customer whose cart is requested
     * @return non-empty cart entity
     * @throws EmptyCartException if the cart is empty or does not exist
     */
    private Cart findNonEmptyCart(Long userId) {

        return cartRepository.findByUserId(userId)
                .filter(cart -> !cart.isEmpty())
                .orElseThrow(EmptyCartException::new);
    }

    /**
     * Locks all books in the cart for update to serialize inventory mutations
     * for the same book, including requests handled by different application
     * instances.
     *
     * @param cart customer cart containing books to lock
     * @return map of locked books keyed by their identifiers
     * @throws BookNotFoundException if any book no longer exists
     */
    private Map<Long, Book> lockBooks(Cart cart) {
        // Acquire book locks in ascending ID order to reduce
        // deadlock risk when concurrent orders contain common books.
        List<Long> bookIds = cart.getItems().stream()
                .map(item -> item.getBook().getId())
                .distinct()
                .sorted()
                .toList();

        Map<Long, Book> lockedBooks = new LinkedHashMap<>();

        for (Long bookId : bookIds) {

            Book book = bookRepository
                    .findByIdForUpdate(bookId)
                    .orElseThrow(() ->
                            new BookNotFoundException(bookId));

            lockedBooks.put(bookId, book);
        }

        return lockedBooks;
    }

    /**
     * Validates that each cart item has sufficient stock in the locked books.
     *
     * @param cart customer cart containing items to validate
     * @param lockedBooks map of locked books keyed by their identifiers
     * @throws InsufficientStockException if any requested quantity is
     *         unavailable
     */
    private void validateStock(
            Cart cart, Map<Long, Book> lockedBooks) {

        for (CartItem item : cart.getItems()) {

            Long bookId = item.getBook().getId();

            Book book = lockedBooks.get(bookId);

            if (!book.hasSufficientStock(item.getQuantity())) {
                log.debug("Checkout rejected due to insufficient stock: "
                        + "bookId={}", book.getId());
                throw new InsufficientStockException(bookId);
            }
        }
    }

    /**
     * Deducts the purchased quantity from each book's inventory.
     *
     * @param cart customer cart containing purchased items
     * @param lockedBooks map of locked books keyed by their identifiers
     */
    private void deductStock(
            Cart cart, Map<Long, Book> lockedBooks) {

        for (CartItem item : cart.getItems()) {

            Book book = lockedBooks.get(
                    item.getBook().getId());

            book.deductStock(item.getQuantity());
        }
    }

    /**
     * Validates the idempotency key to ensure it is not blank and does not
     * exceed the maximum length.
     *
     * @param key idempotency key to validate
     * @throws InvalidRequestException if the key is invalid
     */
    private void validateIdempotencyKey(String key) {

        if (key == null
                || key.isBlank()
                || key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {

            throw new InvalidRequestException(
                    "Idempotency-Key must contain 1 to "
                            + MAX_IDEMPOTENCY_KEY_LENGTH
                            + " characters");
        }
    }

    /**
     * Processes the order total and requires a usable payment reference.
     *
     * @param amount order total to process
     * @return nonblank payment reference
     * @throws PaymentFailedException if processing fails or provides no
     *         usable reference
     */
    private String processPayment(BigDecimal amount) {

        PaymentResult result =
                paymentStrategy.processPayment(amount);

        if (!result.successful()
                || result.reference() == null
                || result.reference().isBlank()) {

            throw new PaymentFailedException();
        }

        return result.reference();
    }
}
