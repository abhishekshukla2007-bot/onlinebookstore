package com.bookstore.identity.controller;

import com.bookstore.identity.dto.LoginRequest;
import com.bookstore.identity.dto.LoginResponse;
import com.bookstore.identity.dto.RegisterRequest;
import com.bookstore.identity.dto.RegisterResponse;
import com.bookstore.identity.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the public HTTP endpoints for account registration and login.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    /**
     * Creates the controller with the authentication workflow service.
     *
     * @param authService service that performs registration and login
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Registers an account and returns its public profile.
     *
     * @param request validated account details
     * @return the newly created account's identifier, name, and email
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(
            @Valid @RequestBody RegisterRequest request) {

        return authService.register(request);
    }

    /**
     * Authenticates an account and returns a bearer access token.
     *
     * @param request validated login credentials
     * @return the access token, token type, and token lifetime
     */
    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request) {

        return authService.login(request);
    }
}
