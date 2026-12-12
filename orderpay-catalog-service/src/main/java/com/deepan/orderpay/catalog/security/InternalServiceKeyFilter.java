
package com.deepan.orderpay.catalog.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

public class InternalServiceKeyFilter extends OncePerRequestFilter {
    private final String expectedKey;
    public InternalServiceKeyFilter(String expectedKey) {
        if (expectedKey == null || expectedKey.isBlank()) {
            throw new IllegalStateException(
                    "Internal service key must be configured"
            );
        }
        this.expectedKey = expectedKey;
    }
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();

        boolean stockEndpoint =
                path.matches(
                        "/api/v1/products/\\d+/stock-(reservations|releases)"
                );

        return !("POST".equalsIgnoreCase(request.getMethod())
                && stockEndpoint);
    }
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String providedKey =
                request.getHeader("X-Internal-Service-Key");
        if (providedKey != null &&
                MessageDigest.isEqual(
                        expectedKey.getBytes(StandardCharsets.UTF_8),
                        providedKey.getBytes(StandardCharsets.UTF_8)
                )) {
            var authentication =
                    new UsernamePasswordAuthenticationToken(
                            "order-service",
                            null,
                            List.of(
                                    new SimpleGrantedAuthority("ROLE_SERVICE")
                            )
                    );
            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);
        }
        filterChain.doFilter(request, response);
    }
}
