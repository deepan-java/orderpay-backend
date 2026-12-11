
package com.deepan.orderpay.order.controller;

import com.deepan.orderpay.order.dto.OrderResponse;
import com.deepan.orderpay.order.dto.UpdateOrderStatusRequest;
import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order createOrder(@RequestBody Order order) {
        return orderService.createOrder(order);
    }

    @PostMapping("/{userId}/place")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(
            @PathVariable Long userId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        return orderService.placeOrder(userId, authorization);
    }

    @PatchMapping("/{orderId}/status")
    public OrderResponse updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request) {

        return orderService.updateOrderStatus(
                orderId,
                request.status()
        );
    }
}
