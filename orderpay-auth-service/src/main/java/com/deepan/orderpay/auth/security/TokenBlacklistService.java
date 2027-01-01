package com.deepan.orderpay.auth.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String BLACKLIST_PREFIX = "blacklist:access:";
    private static final Duration CLOCK_SKEW = Duration.ofSeconds(30);

    private final StringRedisTemplate redisTemplate;

    public void blacklistToken(String tokenId, Instant expiresAt) {

        Duration ttl = Duration.between(
                Instant.now(),
                expiresAt.plus(CLOCK_SKEW)
        );

        if (ttl.isZero() || ttl.isNegative()) {
            return;
        }

        String key = BLACKLIST_PREFIX + tokenId;

        redisTemplate.opsForValue().set(key, "revoked", ttl);
    }

    public boolean isBlacklisted(String tokenId) {

        String key = BLACKLIST_PREFIX + tokenId;

        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}