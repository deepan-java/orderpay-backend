package com.deepan.orderpay.order.consumer;

import com.deepan.orderpay.order.client.CatalogClient;
import com.deepan.orderpay.order.dto.StockReleaseItem;
import com.deepan.orderpay.order.entity.OrderStatus;
import com.deepan.orderpay.order.entity.PaymentStatus;
import com.deepan.orderpay.order.event.PaymentResultEvent;
import com.deepan.orderpay.order.service.OrderPersistenceService;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PaymentResultConsumer {

    private final OrderPersistenceService orderPersistenceService;
    private final CatalogClient catalogClient;

    public PaymentResultConsumer(
            OrderPersistenceService orderPersistenceService,
            CatalogClient catalogClient) {
        this.orderPersistenceService = orderPersistenceService;
        this.catalogClient = catalogClient;
    }

    @KafkaListener(
            topics = "payment-result",
            groupId = "order-service-group"
    )
    public void consumePaymentResult(PaymentResultEvent event) {

        if (event.orderId() == 9002L) {
            System.out.println("Simulating temporary Order Service failure...");
            throw new RuntimeException("Temporary order database failure");
        }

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
            // 1. Update order and payment status
            orderPersistenceService.updatePaymentDetails(
                    event.orderId(),
                    PaymentStatus.FAILED,
                    OrderStatus.CANCELLED
            );
            System.out.println("Order CANCELLED due to payment failure");
            // 2. Retrieve all order items
            List<StockReleaseItem> items =
                    orderPersistenceService.getStockReleaseItems(
                            event.orderId()
                    );
            // 3. Release reserved stock for every product
            for (StockReleaseItem item : items) {
                String idempotencyKey =
                        "order-" + event.orderId()
                                + "-product-" + item.productId()
                                + "-stock-release";
                catalogClient.releaseStock(
                        item.productId(),
                        item.quantity(),
                        idempotencyKey
                );
                System.out.println(
                        "Stock released for Product ID: "
                                + item.productId()
                                + ", Quantity: "
                                + item.quantity()
                                + ", Idempotency Key: "
                                + idempotencyKey
                );
            }
            System.out.println("Saga compensation completed");
        }
    }
}