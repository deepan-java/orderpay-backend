package com.deepan.orderpay.payment.event;

public record PaymentResultEvent(
        Long paymentId,
        Long orderId,
        String status
) {}