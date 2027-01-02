
package com.deepan.orderpay.catalog.service;

import com.deepan.orderpay.catalog.dto.StockReleaseResponse;
import com.deepan.orderpay.catalog.dto.StockReservationResponse;
import com.deepan.orderpay.catalog.exception.StockLockUnavailableException;
import com.deepan.orderpay.catalog.lock.RedisDistributedLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockReservationService {

    static final int MAX_ATTEMPTS = 3;

    private final ProductService productService;

    private final RedisDistributedLockService lockService;

    public StockReservationResponse reserve(
            Long productId, int quantity) {

        // Step 1: Try to acquire the Redis lock.
        String lockToken = lockService.acquireLock(productId);

        // Step 2: Reject if another request owns the lock.
        if (lockToken == null) {
            throw new StockLockUnavailableException(productId);
        }

        try {

            // Step 3: Execute existing stock reservation logic.
            for (int attempt = 1; ; attempt++) {
                try {
                    return productService.reserveStockAtomic(
                            productId, quantity
                    );

                } catch (OptimisticLockingFailureException ex) {

                    if (attempt >= MAX_ATTEMPTS) {
                        throw ex;
                    }

                    pause(attempt);
                }
            }

        } finally {

            // Step 4: Release only our own lock.
            try {
                lockService.releaseLock(productId, lockToken);

            } catch (RuntimeException ex) {
                log.error(
                        "Failed to release stock lock for product {}. "
                                + "The lock will expire through its TTL.",
                        productId,
                        ex
                );
            }
        }
    }

    private void pause(int attempt) {
        try {
            Thread.sleep(
                    ThreadLocalRandom.current()
                            .nextLong(5, 20L * attempt + 5)
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while retrying", ex
            );
        }
    }

    public StockReleaseResponse releaseStock(
            Long productId,
            int quantity,
            String idempotencyKey) {

        return productService.releaseStockAtomic(
                productId,
                quantity,
                idempotencyKey
        );
    }
}
