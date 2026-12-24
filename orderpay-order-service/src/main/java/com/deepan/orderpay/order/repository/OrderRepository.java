
package com.deepan.orderpay.order.repository;

import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.StockCompensationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    // Fetch one customer's orders with pagination
    Page<Order> findByUserId(Long userId, Pageable pageable);
    // Fetch all orders belonging to one customer
    List<Order> findAllByUserId(Long userId);
    @Modifying
    @Query("""
    UPDATE Order o
    SET o.stockCompensationStatus = :processing
    WHERE o.id = :orderId
    AND o.stockCompensationStatus = :notRequired
""")
    int startStockCompensation(
            @Param("orderId") Long orderId,
            @Param("notRequired") StockCompensationStatus notRequired,
            @Param("processing") StockCompensationStatus processing
    );
}
