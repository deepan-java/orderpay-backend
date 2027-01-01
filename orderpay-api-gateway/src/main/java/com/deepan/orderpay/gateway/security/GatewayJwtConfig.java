
package com.deepan.orderpay.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;

@Configuration
public class GatewayJwtConfig {

    @Bean
    public ReactiveJwtDecoder jwtDecoder(
            @Value("${app.security.jwt.secret}") String base64Secret,
            @Value("${app.security.jwt.issuer}") String issuer,
            ReactiveStringRedisTemplate redisTemplate) {

        // Step 1: Decode the Base64 secret
        byte[] secretBytes = Base64.getDecoder().decode(base64Secret);

        // Step 2: Check minimum key length (256 bits)
        if (secretBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must decode to at least 32 bytes"
            );
        }

        // Step 3: Create the HS256 signing key
        SecretKey secretKey = new SecretKeySpec(
                secretBytes,
                "HmacSHA256"
        );

        // Step 4: Create the reactive JWT decoder
        NimbusReactiveJwtDecoder decoder =
                NimbusReactiveJwtDecoder.withSecretKey(secretKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        // Step 5: Validate expiration, not-before and issuer
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        new JwtTimestampValidator(Duration.ofSeconds(30)),
                        new JwtIssuerValidator(issuer)
                )
        );

        // Step 6: Add Redis blacklist validation
        return token -> decoder.decode(token)
                .flatMap(jwt -> {

                    // Extract JWT unique identifier (jti)
                    String tokenId = jwt.getId();

                    if (tokenId == null || tokenId.isBlank()) {
                        return Mono.error(
                                new JwtException("JWT is missing its identifier")
                        );
                    }

                    // Build the Redis blacklist key
                    String key = "blacklist:access:" + tokenId;

                    // Check whether this token has been revoked
                    return redisTemplate.hasKey(key)
                            .defaultIfEmpty(false)
                            .flatMap(blacklisted -> {

                                if (blacklisted) {
                                    return Mono.error(
                                            new OAuth2AuthenticationException(
                                                    new OAuth2Error(
                                                            OAuth2ErrorCodes.INVALID_TOKEN,
                                                            "Token has been revoked",
                                                            null
                                                    )
                                            )
                                    );
                                }

                                return Mono.just(jwt);
                            });
                });
    }

    @Bean
    public ReactiveStringRedisTemplate reactiveStringRedisTemplate(
            ReactiveRedisConnectionFactory connectionFactory) {

        return new ReactiveStringRedisTemplate(connectionFactory);
    }
}
