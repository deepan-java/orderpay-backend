
package com.deepan.orderpay.order.dto;

public record StockReleaseResponse(
        int productId,
        int released,
        int remainingStock
) {}
