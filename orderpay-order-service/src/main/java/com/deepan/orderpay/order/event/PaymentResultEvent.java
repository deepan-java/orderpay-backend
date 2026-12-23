package com.deepan.orderpay.order.event;

public record PaymentResultEvent(
        Long paymentId,
        Long orderId,
        String status
) {}