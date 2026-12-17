package com.bookstore.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI documentation and Swagger UI for the API.
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI bookstoreOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("Online Bookstore API")
                        .version("v1")
                        .description("""
                                REST API for an online bookstore.

                                Supports user registration, JWT authentication,
                                book catalogue, shopping cart management and
                                transactional checkout.

                                Checkout supports idempotency and concurrent
                                inventory protection.
                                """))
                .components(new Components()
                        .addSecuritySchemes(
                                BEARER_AUTH,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}