package com.bookstore.identity.controller;

import com.bookstore.identity.dto.*;
import com.bookstore.identity.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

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
