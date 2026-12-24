
package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.dto.StockReleaseItem;
import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.OrderStatus;
import com.deepan.orderpay.order.entity.PaymentStatus;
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
}
