
package com.deepan.orderpay.catalog.dto;

public record StockReleaseResponse(
        int productId,
        int released,
        int remainingStock
) {}
