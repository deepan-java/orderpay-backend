package com.deepan.orderpay.payment.producer;

import com.deepan.orderpay.payment.event.PaymentResultEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class PaymentResultProducer {

    private static final String TOPIC = "payment-result";
    private final KafkaTemplate<String, PaymentResultEvent> kafkaTemplate;
    public PaymentResultProducer(
            KafkaTemplate<String, PaymentResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }
    public void publishPaymentResult(PaymentResultEvent event) {
        kafkaTemplate.send(
                TOPIC,
                event.orderId().toString(),
                event
        );
        System.out.println("Payment Result Event Published");
        System.out.println("Order ID: " + event.orderId());
        System.out.println("Payment Status: " + event.status());
    }
}