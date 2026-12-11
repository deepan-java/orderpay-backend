package com.deepan.orderpay.order.state;

import com.deepan.orderpay.order.entity.OrderStatus;

public class OrderStateFactory {

    public static OrderState getState(OrderStatus status) {
        return switch (status) {
            case CREATED -> new CreatedState();
            case CONFIRMED -> new ConfirmedState();
            case PROCESSING -> new ProcessingState();
            case SHIPPED -> new ShippedState();
            case DELIVERED -> new DeliveredState();
            case CANCELLED -> new CancelledState();
        };
    }
}