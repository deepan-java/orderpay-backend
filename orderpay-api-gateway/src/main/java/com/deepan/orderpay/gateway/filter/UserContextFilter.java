
package com.deepan.orderpay.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class UserContextFilter implements GlobalFilter, Ordered {



    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        // First remove user headers supplied by the client.
        ServerHttpRequest sanitizedRequest = exchange.getRequest()
                .mutate()
                .headers(headers -> {
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Email");
                    headers.remove("X-User-Roles");
                })
                .build();

        ServerWebExchange sanitizedExchange = exchange.mutate()
                .request(sanitizedRequest)
                .build();

        // Read the authenticated user's security context.
        return ReactiveSecurityContextHolder.getContext()
                .map(context -> context.getAuthentication())
                .filter(authentication ->
                        authentication instanceof JwtAuthenticationToken)
                .cast(JwtAuthenticationToken.class)

                // Extract claims and add trusted headers.
                .map(jwtAuthentication -> {

                    String userId = jwtAuthentication.getToken()
                            .getSubject();

                    String email = jwtAuthentication.getToken()
                            .getClaimAsString("email");

                    String roles = String.join(",",
                            jwtAuthentication.getToken()
                                    .getClaimAsStringList("roles"));
                    ServerHttpRequest request = sanitizedExchange
                            .getRequest()
                            .mutate()
                            .headers(headers -> {
                                headers.set("X-User-Id", userId);
                                headers.set("X-User-Email", email);
                                headers.set("X-User-Roles", roles);
                            })
                            .build();
                    return sanitizedExchange.mutate()
                            .request(request)
                            .build();
                })
                // If there is no JWT authentication, use the sanitized request.
                .defaultIfEmpty(sanitizedExchange)
                // Forward exactly once.
                .flatMap(chain::filter);
    }



    @Override
    public int getOrder() {
        return -1;
    }
}
