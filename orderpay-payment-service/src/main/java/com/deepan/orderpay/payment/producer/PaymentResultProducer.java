
package com.deepan.orderpay.payment.producer;

import com.deepan.orderpay.payment.event.PaymentResultEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class PaymentResultProducer {

    private static final String TOPIC = "payment-result";

    private final KafkaTemplate<String, PaymentResultEvent> kafkaTemplate;

    public PaymentResultProducer(
            KafkaTemplate<String, PaymentResultEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishPaymentResult(PaymentResultEvent event) {

        try {
            SendResult<String, PaymentResultEvent> result =
                    kafkaTemplate.send(
                            TOPIC,
                            event.orderId().toString(),
                            event
                    ).get(10, TimeUnit.SECONDS);

            System.out.println("Payment Result Event Published Successfully");

            System.out.println("Order ID: " + event.orderId());
            System.out.println("Payment Status: " + event.status());

            System.out.println(
                    "Kafka Topic: " + result.getRecordMetadata().topic()
            );

            System.out.println(
                    "Kafka Partition: " + result.getRecordMetadata().partition()
            );

            System.out.println(
                    "Kafka Offset: " + result.getRecordMetadata().offset()
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Payment result publishing was interrupted", e
            );

        } catch (ExecutionException | TimeoutException e) {

            System.err.println(
                    "Failed to publish Payment Result Event for Order ID: "
                            + event.orderId()
            );

            throw new IllegalStateException(
                    "Payment Result Event publishing failed", e
            );
        }
    }
}
