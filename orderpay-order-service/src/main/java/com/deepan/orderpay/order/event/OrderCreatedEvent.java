package com.deepan.orderpay.order.event;

import com.deepan.orderpay.order.entity.PaymentMethod;

import java.math.BigDecimal;

public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        BigDecimal amount,
        String status,
        PaymentMethod paymentMethod
) {
}