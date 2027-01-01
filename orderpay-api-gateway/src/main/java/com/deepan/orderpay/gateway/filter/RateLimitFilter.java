package com.deepan.orderpay.gateway.filter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.Duration;

@Component
public class RateLimitFilter implements GlobalFilter, Ordered {

    private static final String REDIS_KEY_PREFIX = "rate-limit:login:";

    private final ReactiveStringRedisTemplate redisTemplate;

    @Value("${app.rate-limit.login.max-requests}")
    private int maxRequests;

    @Value("${app.rate-limit.login.window-seconds}")
    private long windowSeconds;

    public RateLimitFilter(ReactiveStringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        // Step 1: Apply rate limiting only to login API
        if (!HttpMethod.POST.equals(exchange.getRequest().getMethod())
                || !"/api/v1/auth/login".equals(
                exchange.getRequest().getURI().getPath())) {

            return chain.filter(exchange);
        }

        // Step 2: Identify client IP
        InetSocketAddress remoteAddress =
                exchange.getRequest().getRemoteAddress();

        if (remoteAddress == null || remoteAddress.getAddress() == null) {
            exchange.getResponse().setStatusCode(
                    HttpStatus.SERVICE_UNAVAILABLE
            );
            return exchange.getResponse().setComplete();
        }

        String clientIp = remoteAddress.getAddress().getHostAddress();

        // Step 3: Generate Redis key
        String redisKey = REDIS_KEY_PREFIX + clientIp;

        // Step 4: Increment Redis counter
        return redisTemplate.opsForValue()
                .increment(redisKey)

                .flatMap(count -> {

                    // Step 5: Set expiry only for the first request
                    if (count == 1) {
                        return redisTemplate.expire(
                                redisKey,
                                Duration.ofSeconds(windowSeconds)
                        ).thenReturn(count);
                    }

                    return Mono.just(count);
                })

                .flatMap(count -> {

                    // Step 6: Check request limit
                    if (count > maxRequests) {

                        exchange.getResponse().setStatusCode(
                                HttpStatus.TOO_MANY_REQUESTS
                        );

                        return exchange.getResponse().setComplete();
                    }

                    // Step 7: Allow request
                    return chain.filter(exchange);
                })

                // Step 8: Fail closed if Redis is unavailable
                .onErrorResume(error -> {

                    exchange.getResponse().setStatusCode(
                            HttpStatus.SERVICE_UNAVAILABLE
                    );

                    return exchange.getResponse().setComplete();
                });
    }

    @Override
    public int getOrder() {
        return -1;
    }
}