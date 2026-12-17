package com.bookstore.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.config.Customizer;
import org.springframework.beans.factory.annotation.Value;

/**
 * Configures stateless bearer-token security and public API routes.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Creates the HTTP security configuration.
     */
    public SecurityConfig() {
    }

    /**
     * Builds the security chain for public catalogue/authentication routes and
     * protected customer endpoints.
     *
     * @param http Spring Security HTTP configuration
     * @return configured stateless security filter chain
     * @throws Exception if the security chain cannot be configured
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${springdoc.api-docs.enabled:false}")
            boolean apiDocsEnabled) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED))).oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(Customizer.withDefaults()))
                .authorizeHttpRequests(auth -> {

                    if (apiDocsEnabled) {
                        auth.requestMatchers(
                                HttpMethod.GET,
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml"
                        ).permitAll();
                    }

                    auth.requestMatchers(
                                    HttpMethod.GET,
                                    "/api/v1/books",
                                    "/api/v1/books/*",
                                    "/actuator/health")
                            .permitAll()

                            .requestMatchers(
                                    HttpMethod.POST,
                                    "/api/v1/auth/register",
                                    "/api/v1/auth/login")
                            .permitAll()

                            .requestMatchers(
                                    "/api/v1/cart/**",
                                    "/api/v1/orders/**")
                            .authenticated()

                            .anyRequest().denyAll();
                });

        return http.build();
    }

    /**
     * Provides BCrypt password hashing for account credentials.
     *
     * @return the password encoder used during registration and login
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
