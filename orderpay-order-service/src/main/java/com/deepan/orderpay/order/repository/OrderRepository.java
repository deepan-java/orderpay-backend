
package com.deepan.orderpay.order.repository;

import com.deepan.orderpay.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

}
