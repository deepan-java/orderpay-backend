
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

        System.out.println("Received Payment Result Event");
        System.out.println("Order ID: " + event.orderId());
        System.out.println("Payment Status: " + event.status());

        // =========================================
        // 1. HANDLE SUCCESS PAYMENT
        // =========================================

        if ("SUCCESS".equals(event.status())) {

            boolean updated =
                    orderPersistenceService.applyPaymentResult(
                            event.orderId(),
                            PaymentStatus.SUCCESS,
                            OrderStatus.CONFIRMED
                    );

            if (!updated) {

                System.out.println(
                        "Duplicate or already processed SUCCESS event. Ignoring."
                );

                return;
            }

            System.out.println("Order CONFIRMED successfully");

            return;
        }

        // =========================================
        // 2. HANDLE FAILED PAYMENT
        // =========================================

        if ("FAILED".equals(event.status())) {

            // Start compensation for the first delivery,
            // or resume compensation for a retry.

            boolean compensationStarted =
                    orderPersistenceService
                            .prepareFailedPaymentCompensation(
                                    event.orderId()
                            );

            if (!compensationStarted) {

                System.out.println(
                        "Stock compensation already completed. Ignoring duplicate."
                );

                return;
            }

            System.out.println(
                    "Order CANCELLED due to payment failure"
            );

            System.out.println(
                    "Starting or resuming stock compensation"
            );

            // =========================================
            // 3. RETRIEVE ORDER ITEMS
            // =========================================

            List<StockReleaseItem> items =
                    orderPersistenceService.getStockReleaseItems(
                            event.orderId()
                    );

            // =========================================
            // 4. RELEASE STOCK PRODUCT BY PRODUCT
            // =========================================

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
                );
            }

            // =========================================
            // 5. MARK COMPENSATION COMPLETED
            // =========================================

            orderPersistenceService.completeStockCompensation(
                    event.orderId()
            );

            System.out.println(
                    "Saga compensation completed successfully"
            );

            return;
        }

        // =========================================
        // 6. UNKNOWN PAYMENT STATUS
        // =========================================

        throw new IllegalArgumentException(
                "Unknown payment status: " + event.status()
        );
    }
}
