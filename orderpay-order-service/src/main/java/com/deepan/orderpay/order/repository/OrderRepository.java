
package com.deepan.orderpay.order.repository;

import com.deepan.orderpay.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    // Fetch one customer's orders with pagination
    Page<Order> findByUserId(Long userId, Pageable pageable);
    // Fetch all orders belonging to one customer
    List<Order> findAllByUserId(Long userId);
}
