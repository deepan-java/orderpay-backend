package com.deepan.orderpay.payment.event;

import com.deepan.orderpay.payment.entity.PaymentMethod;

import java.math.BigDecimal;

public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        BigDecimal amount,
        String status,
        PaymentMethod paymentMethod
) {
}