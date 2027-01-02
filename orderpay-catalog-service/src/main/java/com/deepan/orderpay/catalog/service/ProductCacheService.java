
package com.deepan.orderpay.catalog.service;

import com.deepan.orderpay.catalog.lock.RedisDistributedLockService;
import com.deepan.orderpay.catalog.repository.ProductRepository;
import com.deepan.orderpay.catalog.mapper.ProductMapper;
import com.deepan.orderpay.catalog.dto.ProductResponse;
import com.deepan.orderpay.catalog.entity.Product;
import com.deepan.orderpay.catalog.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductCacheService {

    private final CacheManager cacheManager;
    private final RedisDistributedLockService lockService;
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final StringRedisTemplate redisTemplate;

    private static final String NEGATIVE_CACHE_PREFIX =
            "negative:product:";

    private static final String NOT_FOUND = "NOT_FOUND";

    private static final Duration NEGATIVE_CACHE_TTL =
            Duration.ofSeconds(60);

    public ProductResponse getOrLoad(Long productId) {

        String negativeCacheKey =
                NEGATIVE_CACHE_PREFIX + productId;

        // Step 1: Check negative cache.
        String negativeValue = redisTemplate.opsForValue()
                .get(negativeCacheKey);

        if (NOT_FOUND.equals(negativeValue)) {
            log.info("Product {} found in negative cache", productId);
            throw new ResourceNotFoundException("Product", productId);
        }

        Cache cache = cacheManager.getCache("productById");

        if (cache == null) {
            throw new IllegalStateException(
                    "Product cache is not configured");
        }

        // Step 2: Check positive cache before acquiring the lock.
        ProductResponse cachedProduct =
                cache.get(productId, ProductResponse.class);

        if (cachedProduct != null) {
            log.info("Product {} found in positive cache", productId);
            return cachedProduct;
        }

        // Step 3: Acquire a product-specific distributed lock.
        String lockKey = "lock:cache:product:" + productId;
        String lockToken = null;

        try {

            // Wait for another request to populate the cache.
            for (int attempt = 0; attempt < 100; attempt++) {

                lockToken = lockService.acquireLock(lockKey);

                if (lockToken != null) {
                    break;
                }

                Thread.sleep(50);
            }

            if (lockToken == null) {
                throw new IllegalStateException(
                        "Could not acquire cache lock for product "
                                + productId);
            }

            // Step 4: Recheck positive cache after acquiring the lock.
            cachedProduct =
                    cache.get(productId, ProductResponse.class);

            if (cachedProduct != null) {
                log.info(
                        "Product {} populated by another request",
                        productId);
                return cachedProduct;
            }

            // Step 5: Recheck negative cache after acquiring the lock.
            negativeValue = redisTemplate.opsForValue()
                    .get(negativeCacheKey);

            if (NOT_FOUND.equals(negativeValue)) {
                log.info(
                        "Product {} found in negative cache after lock",
                        productId);
                throw new ResourceNotFoundException("Product", productId);
            }

            // Step 6: Query PostgreSQL.
            log.info(
                    "Cache miss. Loading product {} from PostgreSQL",
                    productId);

            Product product = productRepository.findById(productId)
                    .orElse(null);

            if (product == null) {

                // Store negative marker while still holding the lock.
                redisTemplate.opsForValue()
                        .set(
                                negativeCacheKey,
                                NOT_FOUND,
                                NEGATIVE_CACHE_TTL
                        );

                log.info(
                        "Product {} does not exist. Negative cache stored",
                        productId);

                throw new ResourceNotFoundException("Product", productId);
            }

            // Step 7: Convert entity to response.
            ProductResponse response =
                    productMapper.toResponse(product);

            // Step 8: Populate positive Redis cache.
            cache.put(productId, response);

            log.info(
                    "Product {} loaded from PostgreSQL and cached",
                    productId);

            return response;

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while waiting for cache lock",
                    ex);

        } finally {

            // Step 9: Release only the lock owned by this request.
            if (lockToken != null) {
                lockService.releaseLock(lockKey, lockToken);
            }
        }
    }
}
