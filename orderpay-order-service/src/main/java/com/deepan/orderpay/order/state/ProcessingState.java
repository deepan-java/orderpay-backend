package com.deepan.orderpay.order.state;

import com.deepan.orderpay.order.entity.OrderStatus;

public class ProcessingState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.PROCESSING;
    }
    @Override
    public boolean canTransitionTo(OrderStatus newStatus) {
        return newStatus == OrderStatus.SHIPPED;
    }
}