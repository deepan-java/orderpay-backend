package com.deepan.orderpay.order.state;

import com.deepan.orderpay.order.entity.OrderStatus;

public class CreatedState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.CREATED;
    }

    @Override
    public boolean canTransitionTo(OrderStatus newStatus) {

        return newStatus == OrderStatus.CONFIRMED ||
                newStatus == OrderStatus.CANCELLED;
    }
}