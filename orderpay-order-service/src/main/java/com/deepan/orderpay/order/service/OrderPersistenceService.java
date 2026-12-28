
package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.dto.StockReleaseItem;
import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.OrderStatus;
import com.deepan.orderpay.order.entity.PaymentStatus;
import com.deepan.orderpay.order.entity.StockCompensationStatus;
import com.deepan.orderpay.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderPersistenceService {

    private final OrderRepository orderRepository;
    public OrderPersistenceService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Order saveOrder(Order order) {
        return orderRepository.save(order);
    }

    @Transactional
    public Order updateOrder(Order order) {
        return orderRepository.save(order);
    }

    @Transactional
    public Order updatePaymentDetails(
            Long orderId,
            PaymentStatus paymentStatus,
            OrderStatus orderStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));
        order.setPaymentStatus(paymentStatus);
        order.setStatus(orderStatus);
        return orderRepository.save(order);
    }
    @Transactional
    public Order updateOrderStatus(Long orderId, OrderStatus orderStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        order.setStatus(orderStatus);
        return orderRepository.save(order);
    }
    @Transactional(readOnly = true)
    public Order getOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Order not found: " + orderId
                        ));
    }
    @Transactional(readOnly = true)
    public List<StockReleaseItem> getStockReleaseItems(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Order not found: " + orderId
                        ));
        return order.getItems().stream()
                .map(item -> new StockReleaseItem(
                        item.getProductId(),
                        item.getQuantity()
                ))
                .toList();
    }

    @Transactional
    public boolean startStockCompensation(Long orderId) {

        int updatedRows = orderRepository.startStockCompensation(
                orderId,
                StockCompensationStatus.NOT_REQUIRED,
                StockCompensationStatus.PROCESSING
        );
        return updatedRows == 1;
    }

    @Transactional
    public void completeStockCompensation(Long orderId) {
        int updatedRows = orderRepository.completeStockCompensation(
                orderId,
                StockCompensationStatus.PROCESSING,
                StockCompensationStatus.COMPLETED
        );
        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Unable to complete stock compensation for order: " + orderId
            );
        }
    }

    @Transactional
    public boolean applyPaymentResult(
            Long orderId,
            PaymentStatus paymentStatus,
            OrderStatus orderStatus) {

        int updatedRows = orderRepository.applyPaymentResult(
                orderId,
                PaymentStatus.PENDING,
                OrderStatus.CREATED,
                paymentStatus,
                orderStatus
        );
        return updatedRows == 1;
    }

    @Transactional
    public void resetStockCompensation(Long orderId) {

        orderRepository.resetStockCompensation(
                orderId,
                StockCompensationStatus.PROCESSING,
                StockCompensationStatus.NOT_REQUIRED
        );
    }

    @Transactional
    public boolean applyFailedPaymentAndStartCompensation(Long orderId) {

        int updatedRows =
                orderRepository.applyFailedPaymentAndStartCompensation(
                        orderId,
                        PaymentStatus.PENDING,
                        OrderStatus.CREATED,
                        PaymentStatus.FAILED,
                        OrderStatus.CANCELLED,
                        StockCompensationStatus.NOT_REQUIRED,
                        StockCompensationStatus.PROCESSING
                );

        return updatedRows == 1;
    }


    @Transactional
    public boolean prepareFailedPaymentCompensation(Long orderId) {

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Order not found: " + orderId
                        )
                );

        // Compensation already completed.
        if (order.getStockCompensationStatus()
                == StockCompensationStatus.COMPLETED) {

            return false;
        }

        // First delivery: update payment and order status.
        if (order.getPaymentStatus() == PaymentStatus.PENDING
                && order.getStatus() == OrderStatus.CREATED) {

            order.setPaymentStatus(PaymentStatus.FAILED);
            order.setStatus(OrderStatus.CANCELLED);

        }
        // Retry: order is already failed.
        else if (order.getPaymentStatus() == PaymentStatus.FAILED
                && order.getStatus() == OrderStatus.CANCELLED) {

            System.out.println(
                    "Resuming stock compensation for order: " + orderId
            );

        } else {

            throw new IllegalStateException(
                    "Unexpected order state for failed payment. Order ID: "
                            + orderId
            );
        }

        // Start or resume compensation.
        order.setStockCompensationStatus(
                StockCompensationStatus.PROCESSING
        );

        orderRepository.save(order);

        return true;
    }

}
