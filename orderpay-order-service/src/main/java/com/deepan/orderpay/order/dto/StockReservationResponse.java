package com.deepan.orderpay.order.dto;

public record StockReservationResponse(
        Long productId,
        int reserved,
        int remainingStock
) {
}