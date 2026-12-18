package com.bookstore.identity.service;

import com.bookstore.common.exception.InvalidRequestException;
import com.bookstore.identity.dto.LoginRequest;
import com.bookstore.identity.dto.LoginResponse;
import com.bookstore.identity.dto.RegisterRequest;
import com.bookstore.identity.dto.RegisterResponse;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.exception.DuplicateEmailException;
import com.bookstore.identity.exception.InvalidCredentialsException;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.security.JwtService;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;


/**
 * Unit tests for registration and login business rules in {@link AuthService}.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    /** Verifies registration normalizes the email and stores an encoded password. */
    @Test
    void shouldRegisterUserWithEncodedPassword() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "USER@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("user@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");

        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = authService.register(request);

        assertThat(response.name()).isEqualTo("Test User");
        assertThat(response.email()).isEqualTo("user@example.com");

        verify(userRepository).saveAndFlush(argThat(user ->
                user.getPasswordHash().equals("encoded-password")
                        && user.getEmail().equals("user@example.com")
        ));
    }

    /** Verifies registration rejects an email that is already in use. */
    @Test
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "user@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("user@example.com"))
                .thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class);

        verify(userRepository, never())
                .saveAndFlush(any(User.class));
    }

    /** Verifies valid credentials produce a bearer token response. */
    @Test
    void shouldLoginWithValidCredentials() {

        User user = new User(
                "Test User",
                "user@example.com",
                "encoded-password"
        );

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "Password123", "encoded-password"))
                .thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("sample-jwt-token");

        when(jwtService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response = authService.login(
                new LoginRequest(
                        "user@example.com", "Password123"));

        assertThat(response.accessToken())
                .isEqualTo("sample-jwt-token");

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    /** Verifies an incorrect password fails without issuing a token. */
    @Test
    void shouldRejectIncorrectPassword() {

        User user = new User(
                "Test User",
                "user@example.com",
                "encoded-password"
        );

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "WrongPassword", "encoded-password"))
                .thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest(
                        "user@example.com", "WrongPassword")))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(jwtService);
    }

    /** Verifies an unknown email fails without issuing a token. */
    @Test
    void shouldRejectUnknownEmail() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(
                new LoginRequest(
                        "unknown@example.com", "Password123")))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectRegistrationPasswordExceeding72Bytes() {

        String password = "é".repeat(37);

        RegisterRequest request = new RegisterRequest(
                "Test User",
                "user@example.com",
                password);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Password must not exceed 72 UTF-8 bytes");

        verifyNoInteractions(
                userRepository, passwordEncoder, jwtService);
    }

    @Test
    void shouldRejectLoginPasswordExceeding72Bytes() {

        LoginRequest request = new LoginRequest(
                "user@example.com",
                "é".repeat(37));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(
                userRepository, passwordEncoder, jwtService);
    }

    @Test
    void shouldThrowDuplicateEmailExceptionWhenEmailConstraintIsViolated() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encoded-password");

        ConstraintViolationException constraintViolation =
                new ConstraintViolationException(
                        "Duplicate email",
                        new SQLException("Unique violation", "23505"),
                        "PUBLIC.UK_USERS_EMAIL INDEX PUBLIC.UK_USERS_EMAIL_INDEX_4"
                );

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Integrity violation",
                        constraintViolation
                ));

        assertThrows(
                DuplicateEmailException.class,
                () -> authService.register(request)
        );
    }

    @Test
    void shouldPropagateUnrelatedIntegrityViolation() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encoded-password");

        ConstraintViolationException constraintViolation =
                new ConstraintViolationException(
                        "Primary key violation",
                        new SQLException("Unique violation", "23505"),
                        "PRIMARY_KEY_4"
                );

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Integrity violation",
                        constraintViolation
                );

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(databaseException);

        DataIntegrityViolationException actualException =
                assertThrows(
                        DataIntegrityViolationException.class,
                        () -> authService.register(request)
                );

        assertSame(databaseException, actualException);
    }

    @Test
    void shouldPropagateGenericIntegrityViolation() {
        RegisterRequest request = new RegisterRequest(
                "Test User",
                "test@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encoded-password");

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException("Database failure");

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(databaseException);

        assertSame(
                databaseException,
                assertThrows(
                        DataIntegrityViolationException.class,
                        () -> authService.register(request)
                )
        );
    }
}
