
package com.deepan.orderpay.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;

@Configuration
public class GatewayJwtConfig {

    @Bean
    public ReactiveJwtDecoder jwtDecoder(
            @Value("${app.security.jwt.secret}") String base64Secret,
            @Value("${app.security.jwt.issuer}") String issuer) {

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

        return decoder;
    }
}
