package com.deepan.orderpay.order.state;

import com.deepan.orderpay.order.entity.OrderStatus;

public class ConfirmedState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.CONFIRMED;
    }

    @Override
    public boolean canTransitionTo(OrderStatus newStatus) {

        return newStatus == OrderStatus.PROCESSING ||
                newStatus == OrderStatus.CANCELLED;
    }
}