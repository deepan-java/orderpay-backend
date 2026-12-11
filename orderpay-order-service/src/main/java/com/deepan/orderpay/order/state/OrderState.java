package com.deepan.orderpay.order.state;
import com.deepan.orderpay.order.entity.OrderStatus;

public interface OrderState {
    OrderStatus getStatus();
    boolean canTransitionTo(OrderStatus newStatus);

}