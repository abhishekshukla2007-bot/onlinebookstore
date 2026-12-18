package com.bookstore.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configures Cross-Origin Resource Sharing (CORS) for the API.
 */
@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig {

    /**
     * Creates the API's CORS configuration.
     */
    public CorsConfig() {
    }

    private static final String IDEMPOTENCY_KEY_HEADER =
            "Idempotency-Key";

    private static final long PREFLIGHT_MAX_AGE_SECONDS = 3600L;

    /**
     * Creates the CORS configuration source for the API.
     *
     * @param corsProperties configured CORS properties
     * @return CORS configuration source
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            CorsProperties corsProperties) {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                corsProperties.allowedOrigins());

        configuration.setAllowedMethods(List.of(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()
        ));

        configuration.setAllowedHeaders(List.of(
                HttpHeaders.AUTHORIZATION,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT,
                IDEMPOTENCY_KEY_HEADER
        ));

        configuration.setExposedHeaders(List.of(
                HttpHeaders.LOCATION
        ));

        // Authentication uses bearer tokens rather than cookies.
        configuration.setAllowCredentials(false);

        configuration.setMaxAge(PREFLIGHT_MAX_AGE_SECONDS);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/api/v1/**", configuration);

        return source;
    }
}