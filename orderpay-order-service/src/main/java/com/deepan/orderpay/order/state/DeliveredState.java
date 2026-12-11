package com.deepan.orderpay.order.state;

import com.deepan.orderpay.order.entity.OrderStatus;

public class DeliveredState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.DELIVERED;
    }

    @Override
    public boolean canTransitionTo(OrderStatus newStatus) {
        return false;
    }
}