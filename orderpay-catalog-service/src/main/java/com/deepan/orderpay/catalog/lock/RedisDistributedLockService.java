
package com.deepan.orderpay.catalog.lock;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class RedisDistributedLockService {

    private final StringRedisTemplate redisTemplate;

    private static final Duration LOCK_TTL =
            Duration.ofSeconds(10);

    private static final String RELEASE_LOCK_SCRIPT = """
            if redis.call("get", KEYS[1]) == ARGV[1] then
                return redis.call("del", KEYS[1])
            else
                return 0
            end
            """;

    public RedisDistributedLockService(
            StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // Existing stock-lock method
    public String acquireLock(Long productId) {
        String lockKey = "lock:stock:product:" + productId;
        return acquireLock(lockKey);
    }

    // New generic lock method
    public String acquireLock(String lockKey) {

        String lockToken = UUID.randomUUID().toString();

        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(
                        lockKey,
                        lockToken,
                        LOCK_TTL
                );

        if (!Boolean.TRUE.equals(acquired)) {
            return null;
        }

        return lockToken;
    }

    // Existing stock-lock method
    public void releaseLock(
            Long productId,
            String lockToken) {

        String lockKey = "lock:stock:product:" + productId;
        releaseLock(lockKey, lockToken);
    }

    // New generic release method
    public void releaseLock(
            String lockKey,
            String lockToken) {

        DefaultRedisScript<Long> script =
                new DefaultRedisScript<>();

        script.setScriptText(RELEASE_LOCK_SCRIPT);
        script.setResultType(Long.class);

        redisTemplate.execute(
                script,
                Collections.singletonList(lockKey),
                lockToken
        );
    }
}
