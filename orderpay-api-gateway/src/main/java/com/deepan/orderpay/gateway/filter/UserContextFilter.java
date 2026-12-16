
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

        return ReactiveSecurityContextHolder.getContext()
                .map(context -> context.getAuthentication())
                .filter(authentication ->
                        authentication instanceof JwtAuthenticationToken)
                .cast(JwtAuthenticationToken.class)
                .map(jwtAuthentication -> {

                    String userId = jwtAuthentication.getToken()
                            .getSubject();

                    String email = jwtAuthentication.getToken()
                            .getClaimAsString("email");

                    String roles = String.join(",",
                            jwtAuthentication.getToken()
                                    .getClaimAsStringList("roles"));

                    ServerHttpRequest request = exchange.getRequest()
                            .mutate()
                            .headers(headers -> {
                                headers.remove("X-User-Id");
                                headers.remove("X-User-Email");
                                headers.remove("X-User-Roles");

                                headers.set("X-User-Id", userId);
                                headers.set("X-User-Email", email);
                                headers.set("X-User-Roles", roles);
                            })
                            .build();

                    return exchange.mutate()
                            .request(request)
                            .build();
                })
                .flatMap(updatedExchange -> chain.filter(updatedExchange)
                )
                .switchIfEmpty(Mono.defer(() -> chain.filter(exchange)));
    }


    @Override
    public int getOrder() {
        return -1;
    }
}
