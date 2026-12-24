package com.deepan.orderpay.catalog.repository;

import com.deepan.orderpay.catalog.entity.StockReleaseOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StockReleaseOperationRepository
        extends JpaRepository<StockReleaseOperation, Long> {
    Optional<StockReleaseOperation> findByIdempotencyKey(
            String idempotencyKey
    );
}