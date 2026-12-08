
package com.deepan.orderpay.order.repository;

import com.deepan.orderpay.order.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
}
