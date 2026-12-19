package com.deepan.orderpay.order.client;

import com.deepan.orderpay.order.dto.PaymentRequest;
import com.deepan.orderpay.order.dto.PaymentResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(
        name = "payment-service",
        url = "${services.payment.url}",
        configuration = PaymentFeignConfig.class
)
public interface PaymentClient {

    @PostMapping("/api/v1/payments")
    PaymentResponse processPayment(
            @RequestBody PaymentRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey
    );
}