
package com.deepan.orderpay.order.controller;

import com.deepan.orderpay.order.dto.OrderResponse;
import com.deepan.orderpay.order.dto.OrderStatusSummaryResponse;
import com.deepan.orderpay.order.dto.UpdateOrderStatusRequest;
import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.PaymentMethod;
import com.deepan.orderpay.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.deepan.orderpay.order.dto.OrderHistoryResponse;
import org.springframework.data.domain.Page;

import java.util.Map;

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
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam PaymentMethod paymentMethod) {

        return orderService.placeOrder(
                userId,
                authorization,
                paymentMethod
        );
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

    @GetMapping("/user/{userId}")
    public Page<OrderHistoryResponse> getOrderHistory(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction) {
        return orderService.getOrderHistory(
                userId,
                page,
                size,
                sortBy,
                direction
        );
    }

    @GetMapping("/user/{userId}/summary")
    public Map<String, OrderStatusSummaryResponse> getOrderStatusSummary(
            @PathVariable Long userId) {
        return orderService.getOrderStatusSummary(userId);
    }
}
