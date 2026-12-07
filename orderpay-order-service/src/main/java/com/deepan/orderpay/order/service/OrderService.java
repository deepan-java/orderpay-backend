
package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.OrderItem;
import com.deepan.orderpay.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Order createOrder(Order order) {
        // Set the parent Order reference for every OrderItem
        for (OrderItem item : order.getItems()) {
            item.setOrder(order);
        }
        return orderRepository.save(order);
    }
}
