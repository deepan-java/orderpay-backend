
package com.deepan.orderpay.order.repository;

import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.OrderStatus;
import com.deepan.orderpay.order.entity.PaymentStatus;
import com.deepan.orderpay.order.entity.StockCompensationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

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

    @Modifying
    @Query("""
    UPDATE Order o
    SET o.stockCompensationStatus = :completed
    WHERE o.id = :orderId
    AND o.stockCompensationStatus = :processing
""")
    int completeStockCompensation(
            @Param("orderId") Long orderId,
            @Param("processing") StockCompensationStatus processing,
            @Param("completed") StockCompensationStatus completed
    );


    @Modifying
    @Query("""
    UPDATE Order o
    SET o.paymentStatus = :paymentStatus,
        o.status = :orderStatus
    WHERE o.id = :orderId
      AND o.paymentStatus = :pending
      AND o.status = :created
""")
    int applyPaymentResult(
            @Param("orderId") Long orderId,
            @Param("pending") PaymentStatus pending,
            @Param("created") OrderStatus created,
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("orderStatus") OrderStatus orderStatus
    );

    @Modifying
    @Query("""
    UPDATE Order o
    SET o.stockCompensationStatus = :notRequired
    WHERE o.id = :orderId
      AND o.stockCompensationStatus = :processing
""")
    int resetStockCompensation(
            @Param("orderId") Long orderId,
            @Param("processing") StockCompensationStatus processing,
            @Param("notRequired") StockCompensationStatus notRequired
    );

    @Modifying
    @Query("""
    UPDATE Order o
    SET o.paymentStatus = :failed,
        o.status = :cancelled,
        o.stockCompensationStatus = :processing
    WHERE o.id = :orderId
      AND o.paymentStatus = :pending
      AND o.status = :created
      AND o.stockCompensationStatus = :notRequired
""")
    int applyFailedPaymentAndStartCompensation(
            @Param("orderId") Long orderId,
            @Param("pending") PaymentStatus pending,
            @Param("created") OrderStatus created,
            @Param("failed") PaymentStatus failed,
            @Param("cancelled") OrderStatus cancelled,
            @Param("notRequired") StockCompensationStatus notRequired,
            @Param("processing") StockCompensationStatus processing
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    Optional<Order> findByIdForUpdate(
            @Param("orderId") Long orderId
    );

}
