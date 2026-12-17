package com.bookstore.identity.service;

import com.bookstore.common.exception.InvalidRequestException;
import com.bookstore.identity.dto.*;
import com.bookstore.identity.entity.User;
import com.bookstore.identity.exception.*;
import com.bookstore.identity.repository.UserRepository;
import com.bookstore.security.JwtService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Implements account registration and credential-based authentication.
 */
@Service
public class AuthService {

    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Creates the service with account persistence, password hashing, and
     * token-generation dependencies.
     *
     * @param userRepository account persistence operations
     * @param passwordEncoder encoder used to hash and verify passwords
     * @param jwtService service that issues signed access tokens
     */
    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Validates and creates an account, storing only an encoded password.
     *
     * @param request requested account details
     * @return the public details of the newly created account
     * @throws DuplicateEmailException if the normalized email is already used
     * @throws InvalidRequestException if the password exceeds the encoder's
     *         supported UTF-8 length
     */
    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        validatePasswordLength(request.password());

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }

        User user = new User(
                request.name().trim(),
                email,
                passwordEncoder.encode(request.password())
        );

        User savedUser;

        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            // Protect against concurrent duplicate registrations.
            throw new DuplicateEmailException();
        }

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail()
        );
    }

    /**
     * Verifies credentials and issues a signed access token on success.
     *
     * @param request login email and plaintext password
     * @return bearer token details for the authenticated account
     * @throws InvalidCredentialsException if the account is unknown, the
     *         password is incorrect, or its encoded length is unsupported
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
            throw new InvalidCredentialsException();
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(
                request.password(), user.getPasswordHash())) {

            throw new InvalidCredentialsException();
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }

    /**
     * Trims surrounding whitespace and lowercases an email consistently
     * regardless of the host machine's locale.
     *
     * @param email email address to normalize
     * @return normalized email address
     */
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Enforces BCrypt's maximum supported password input size in UTF-8 bytes.
     *
     * @param password plaintext password to validate
     * @throws InvalidRequestException if the encoded value exceeds 72 bytes
     */
    private void validatePasswordLength(String password) {
        //Respect BCrypt's password input limit
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
            throw new InvalidRequestException(
                    "Password must not exceed 72 UTF-8 bytes");
        }
    }
}
