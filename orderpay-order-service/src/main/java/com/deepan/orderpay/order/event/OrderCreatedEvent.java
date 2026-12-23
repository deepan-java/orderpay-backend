package com.deepan.orderpay.order.event;

import java.math.BigDecimal;

public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        BigDecimal amount,
        String status
) {
}