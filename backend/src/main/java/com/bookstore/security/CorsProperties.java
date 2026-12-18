package com.bookstore.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configuration properties for Cross-Origin Resource Sharing (CORS).
 *
 * @param allowedOrigins origins permitted to access the API
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    /**
     * Creates immutable CORS properties, treating missing origins as empty.
     *
     * @param allowedOrigins configured origins, or {@code null}
     */
    public CorsProperties {
        allowedOrigins = allowedOrigins == null
                ? List.of()
                : List.copyOf(allowedOrigins);
    }
}