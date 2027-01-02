package com.deepan.orderpay.catalog.exception;

public class StockLockUnavailableException extends BusinessException {

    public StockLockUnavailableException(Long productId) {
        super(
                "STOCK_LOCK_UNAVAILABLE",
                "Stock reservation is already in progress for product "
                        + productId + ". Please retry."
        );
    }
}