package com.deepan.orderpay.catalog.config;

import com.deepan.orderpay.catalog.security.ApiAccessDeniedHandler;
import com.deepan.orderpay.catalog.security.ApiAuthenticationEntryPoint;
import com.deepan.orderpay.catalog.security.JwtProperties;

import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            ApiAuthenticationEntryPoint entryPoint,
            ApiAccessDeniedHandler accessDeniedHandler,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {

        http
                .cors(Customizer.withDefaults())

                .csrf(csrf -> csrf.disable())

                .sessionManagement(s ->
                        s.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .headers(headers -> headers

                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER
                        ))

                        .addHeaderWriter(
                                new DelegatingRequestMatcherHeaderWriter(
                                        request -> request.getRequestURI().startsWith("/api/"),
                                        new StaticHeadersWriter(
                                                "Content-Security-Policy",
                                                "default-src 'none'; frame-ancestors 'none'"
                                        )
                                )
                        )
                )

                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )


                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()

                        // 1. Sensitive GET endpoints must come first
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/reports/**",
                                "/api/v1/products/reports/**",
                                "/api/v1/categories/product-counts"
                        ).hasRole("ADMIN")

                        // 2. Other GET endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/**"
                        ).hasAnyRole("USER", "ADMIN")

                        // 3. All POST endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/**"
                        ).hasRole("ADMIN")

                        // 4. All PUT endpoints
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/**"
                        ).hasRole("ADMIN")

                        // 5. All PATCH endpoints
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/**"
                        ).hasRole("ADMIN")

                        // 6. All DELETE endpoints
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/**"
                        ).hasRole("ADMIN")

                        // 7. Default deny
                        .anyRequest().denyAll()
                )


                .oauth2ResourceServer(oauth -> oauth
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                );

        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties properties) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(
                        new SecretKeySpec(
                                decodeSecret(properties.secret()),
                                "HmacSHA256"
                        )
                )
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(
                        properties.issuer()
                )
        );

        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authorities =
                new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("roles");

        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(authorities);

        return converter;
    }

    private static byte[] decodeSecret(String base64) {

        byte[] bytes;

        try {
            bytes = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {

            throw new IllegalStateException(
                    "app.security.jwt.secret must be valid Base64",
                    e
            );
        }

        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "app.security.jwt.secret must decode to at least 32 bytes (256 bits)"
            );
        }

        return bytes;
    }
}