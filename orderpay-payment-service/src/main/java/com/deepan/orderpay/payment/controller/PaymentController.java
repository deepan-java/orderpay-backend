package com.deepan.orderpay.payment.controller;

import com.deepan.orderpay.payment.dto.PaymentRequest;
import com.deepan.orderpay.payment.dto.PaymentResponse;
import com.deepan.orderpay.payment.dto.PaymentStatusCountResponse;
import com.deepan.orderpay.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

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

    @GetMapping("/order/{orderId}/history")
    public List<PaymentResponse> getPaymentHistory(
            @PathVariable Long orderId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return paymentService.getPaymentHistory(orderId, page, size);
    }

    @GetMapping("/reports/successful-total")
    public BigDecimal getTotalSuccessfulPaymentAmount() {
        return paymentService.getTotalSuccessfulPaymentAmount();
    }

    @GetMapping("/reports/status-counts")
    public PaymentStatusCountResponse getPaymentStatusCounts() {
        return paymentService.getPaymentStatusCounts();
    }
}
