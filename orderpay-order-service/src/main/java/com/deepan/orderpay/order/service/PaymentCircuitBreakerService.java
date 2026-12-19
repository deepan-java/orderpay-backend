package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.client.PaymentClient;
import com.deepan.orderpay.order.dto.PaymentRequest;
import com.deepan.orderpay.order.dto.PaymentResponse;

import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentCircuitBreakerService {

    private final PaymentClient paymentClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public PaymentCircuitBreakerService(
            PaymentClient paymentClient,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.paymentClient = paymentClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public PaymentResponse processPayment(
            PaymentRequest request,
            String idempotencyKey) {

        CircuitBreaker circuitBreaker =
                circuitBreakerFactory.create("paymentService");

        return circuitBreaker.run(
                () -> paymentClient.processPayment(request, idempotencyKey),
                exception -> {
                    throw new RuntimeException(
                            "Payment Service is currently unavailable.",
                            exception
                    );
                }
        );
    }
}