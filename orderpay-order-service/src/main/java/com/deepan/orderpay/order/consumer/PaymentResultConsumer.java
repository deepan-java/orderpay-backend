package com.deepan.orderpay.order.consumer;

import com.deepan.orderpay.order.entity.OrderStatus;
import com.deepan.orderpay.order.entity.PaymentStatus;
import com.deepan.orderpay.order.event.PaymentResultEvent;
import com.deepan.orderpay.order.service.OrderPersistenceService;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class PaymentResultConsumer {

    private final OrderPersistenceService orderPersistenceService;

    public PaymentResultConsumer(
            OrderPersistenceService orderPersistenceService) {
        this.orderPersistenceService = orderPersistenceService;
    }

    @KafkaListener(
            topics = "payment-result",
            groupId = "order-service-group"
    )
    public void consumePaymentResult(PaymentResultEvent event) {

        System.out.println("Received Payment Result Event");

        System.out.println("Payment ID: " + event.paymentId());
        System.out.println("Order ID: " + event.orderId());
        System.out.println("Payment Status: " + event.status());

        if ("SUCCESS".equals(event.status())) {

            orderPersistenceService.updatePaymentDetails(
                    event.orderId(),
                    PaymentStatus.SUCCESS,
                    OrderStatus.CONFIRMED
            );

            System.out.println("Order CONFIRMED successfully");

        } else if ("FAILED".equals(event.status())) {

            orderPersistenceService.updatePaymentDetails(
                    event.orderId(),
                    PaymentStatus.FAILED,
                    OrderStatus.CANCELLED
            );

            System.out.println("Order CANCELLED due to payment failure");

        } else {
            throw new IllegalArgumentException(
                    "Unknown payment status: " + event.status()
            );
        }
    }
}