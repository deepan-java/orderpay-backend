
package com.deepan.orderpay.order.controller;

import com.deepan.orderpay.order.dto.PaymentRequest;
import com.deepan.orderpay.order.dto.PaymentResponse;
import com.deepan.orderpay.order.service.PaymentCircuitBreakerService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/test/payments")
public class PaymentTestController {

    private final PaymentCircuitBreakerService paymentService;

    public PaymentTestController(
            PaymentCircuitBreakerService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public PaymentResponse processPayment(
            @RequestBody PaymentRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {

        return paymentService.processPayment(request, idempotencyKey);
    }
}
