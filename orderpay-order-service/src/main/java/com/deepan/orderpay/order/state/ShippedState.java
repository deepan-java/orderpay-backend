package com.deepan.orderpay.order.state;

import com.deepan.orderpay.order.entity.OrderStatus;

public class ShippedState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.SHIPPED;
    }

    @Override
    public boolean canTransitionTo(OrderStatus newStatus) {

        return newStatus == OrderStatus.DELIVERED;
    }
}