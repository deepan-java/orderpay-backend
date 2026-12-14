package com.deepan.orderpay.payment.controller;

import com.deepan.orderpay.payment.dto.PaymentRequest;
import com.deepan.orderpay.payment.dto.PaymentResponse;
import com.deepan.orderpay.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse processPayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return paymentService.processPayment(request, idempotencyKey);
    }
}
