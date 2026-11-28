package com.deepan.orderpay.catalog.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig {

    private static final Pattern EXACT_ORIGIN =
            Pattern.compile("^https?://[A-Za-z0-9.-]+(:\\d{1,5})?$");

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            CorsProperties properties) {

        for (String origin : properties.allowedOrigins()) {
            if (origin == null || !EXACT_ORIGIN.matcher(origin).matches()) {
                throw new IllegalStateException(
                        "app.cors.allowed-origins must list exact origins");
            }
        }

        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(properties.allowedOrigins());

        config.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );

        config.setAllowedHeaders(
                List.of("Authorization", "Content-Type", "Accept")
        );

        config.setExposedHeaders(List.of("Location"));

        config.setAllowCredentials(false);

        config.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/api/**", config);

        return source;
    }
}