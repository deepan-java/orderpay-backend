
package com.deepan.orderpay.order.repository;

import com.deepan.orderpay.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

}
