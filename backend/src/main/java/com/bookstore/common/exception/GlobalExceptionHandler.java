package com.bookstore.common.exception;

import com.bookstore.cart.exception.CartItemNotFoundException;
import com.bookstore.catalogue.exception.BookNotFoundException;
import com.bookstore.catalogue.exception.InsufficientStockException;
import com.bookstore.identity.exception.DuplicateEmailException;
import com.bookstore.identity.exception.InvalidCredentialsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Converts application exceptions and request validation failures into
 * consistent RFC 9457 problem responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Creates a not-found response for a book lookup that could not be
     * satisfied.
     *
     * @param exception the exception describing the missing book
     * @return a problem response with HTTP 404 status
     */
    @ExceptionHandler(BookNotFoundException.class)
    public ProblemDetail handleBookNotFound(
            BookNotFoundException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage());

        problem.setTitle("Book Not Found");

        return problem;
    }

    /**
     * Creates a bad-request response for an invalid application request.
     *
     * @param exception the exception describing the invalid request
     * @return a problem response with HTTP 400 status
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ProblemDetail handleInvalidRequest(
            InvalidRequestException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage());

        problem.setTitle("Invalid Request");

        return problem;
    }

    /**
     * Creates a response for validation failures on handler method parameters.
     *
     * @param exception the validation failure and its HTTP status
     * @return a problem response describing the invalid parameters
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleValidation(
            HandlerMethodValidationException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                exception.getStatusCode(),
                "One or more request parameters are invalid");

        problem.setTitle("Validation Failed");

        return problem;
    }

    /**
     * Reports a request parameter that cannot be converted to its required
     * type.
     *
     * @param exception the conversion failure
     * @return a problem response with HTTP 400 status
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter: "
                        + exception.getName());

        problem.setTitle("Invalid Parameter");

        return problem;
    }

    /**
     * Reports an attempt to register an email address that is already in use.
     *
     * @param exception the duplicate-email failure
     * @return a problem response with HTTP 409 status
     */
    @ExceptionHandler(DuplicateEmailException.class)
    public ProblemDetail handleDuplicateEmail(
            DuplicateEmailException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, exception.getMessage());

        problem.setTitle("Duplicate Email");

        return problem;
    }

    /**
     * Reports failed authentication without exposing whether the email or
     * password was incorrect.
     *
     * @param exception the invalid-credentials failure
     * @return a problem response with HTTP 401 status
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(
            InvalidCredentialsException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED, exception.getMessage());

        problem.setTitle("Authentication Failed");

        return problem;
    }

    /**
     * Returns field-level details for invalid request-body values.
     *
     * @param exception the binding failure containing the invalid fields
     * @return a problem response with HTTP 400 status and field errors
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleRequestBodyValidation(
            MethodArgumentNotValidException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "One or more request fields are invalid");

        problem.setTitle("Validation Failed");

        var errors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> java.util.Map.of(
                        "field", error.getField(),
                        "message", error.getDefaultMessage() == null
                                ? "Invalid value"
                                : error.getDefaultMessage()))
                .toList();

        problem.setProperty("errors", errors);

        return problem;
    }

    /**
     * Creates a conflict response for an attempt to purchase more books than
     * are available in stock.
     *
     * @param exception the exception describing the insufficient stock
     * @return a problem response with HTTP 409 status
     */
    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail handleInsufficientStock(
            InsufficientStockException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage());

        problem.setTitle("Insufficient Stock");

        return problem;
    }

    /**
     * Creates a not-found response for a cart item lookup that could not be
     * satisfied.
     *
     * @param exception the exception describing the missing cart item
     * @return a problem response with HTTP 404 status
     */
    @ExceptionHandler(CartItemNotFoundException.class)
    public ProblemDetail handleCartItemNotFound(
            CartItemNotFoundException exception) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage());

        problem.setTitle("Cart Item Not Found");

        return problem;
    }

}
