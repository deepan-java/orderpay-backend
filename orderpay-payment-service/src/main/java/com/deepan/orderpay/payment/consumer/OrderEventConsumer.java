package com.deepan.orderpay.payment.consumer;

import com.deepan.orderpay.payment.dto.PaymentRequest;
import com.deepan.orderpay.payment.dto.PaymentResponse;
import com.deepan.orderpay.payment.event.OrderCreatedEvent;
import com.deepan.orderpay.payment.event.PaymentResultEvent;
import com.deepan.orderpay.payment.service.PaymentService;
import com.deepan.orderpay.payment.producer.PaymentResultProducer;
import com.deepan.orderpay.payment.event.PaymentResultEvent;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class OrderEventConsumer {

    private final PaymentService paymentService;
    private final PaymentResultProducer paymentResultProducer;

    public OrderEventConsumer(
            PaymentService paymentService,
            PaymentResultProducer paymentResultProducer) {

        this.paymentService = paymentService;
        this.paymentResultProducer = paymentResultProducer;
    }

    @KafkaListener(topics = "order-created", groupId = "payment-service-group")
    public void consumeOrderCreatedEvent(OrderCreatedEvent event) {

        if (Long.valueOf(9001L).equals(event.orderId())) {
            System.out.println("Simulating temporary technical failure...");
            throw new RuntimeException("Temporary payment database failure");
        }

        System.out.println("Received Order Created Event");
        System.out.println("Order ID: " + event.orderId());
        System.out.println("User ID: " + event.userId());
        System.out.println("Amount: " + event.amount());
        System.out.println("Payment Method: " + event.paymentMethod());

        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setOrderId(event.orderId());
        paymentRequest.setAmount(event.amount());
        paymentRequest.setPaymentMethod(event.paymentMethod());

        String idempotencyKey = "order-" + event.orderId() + "-payment";

        PaymentResponse response =
                paymentService.processPayment(paymentRequest, idempotencyKey);

        System.out.println("Payment ID: " + response.getPaymentId());
        System.out.println("Payment Status: " + response.getStatus());

        // Create payment result event
        PaymentResultEvent resultEvent = new PaymentResultEvent(
                response.getPaymentId(),
                event.orderId(),
                response.getStatus().name()
        );

        // Publish payment result to Kafka
        paymentResultProducer.publishPaymentResult(resultEvent);
    }
}