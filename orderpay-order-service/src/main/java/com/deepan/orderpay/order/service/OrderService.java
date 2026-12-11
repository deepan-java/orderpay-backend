
package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.client.CatalogClient;
import com.deepan.orderpay.order.dto.OrderItemResponse;
import com.deepan.orderpay.order.dto.OrderResponse;
import com.deepan.orderpay.order.dto.ProductResponse;
import com.deepan.orderpay.order.entity.Cart;
import com.deepan.orderpay.order.entity.CartItem;
import com.deepan.orderpay.order.entity.Order;
import com.deepan.orderpay.order.entity.OrderItem;
import com.deepan.orderpay.order.repository.CartRepository;
import com.deepan.orderpay.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.deepan.orderpay.order.entity.OrderStatus;
import com.deepan.orderpay.order.state.OrderState;
import com.deepan.orderpay.order.state.OrderStateFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CatalogClient catalogClient;

    public OrderService(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            CatalogClient catalogClient) {

        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.catalogClient = catalogClient;
    }

    @Transactional
    public OrderResponse placeOrder(Long userId, String authorization) {

        // 1. Find the customer's cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Cart not found"));

        // 2. Check whether the cart contains items
        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        // 3. Create a new Order
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(OrderStatus.CREATED);
        order.setCreatedAt(LocalDateTime.now());

        BigDecimal total = BigDecimal.ZERO;

        // 4. Process every cart item
        for (CartItem cartItem : cart.getItems()) {

            // Fetch current product details from Catalog Service
            ProductResponse product =
                    catalogClient.getProductById(cartItem.getProductId(),authorization);

            // Calculate subtotal
            BigDecimal subtotal = product.price()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()));

            // Add subtotal to order total
            total = total.add(subtotal);

            // Create an OrderItem snapshot
            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.id());
            orderItem.setProductName(product.name());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(product.price());
            orderItem.setSubtotal(subtotal);

            // Maintain both sides of the relationship
            order.addItem(orderItem);
        }

        // 5. Set the final order amount
        order.setTotalAmount(total);

        // 6. Save order and all its items
        Order savedOrder = orderRepository.save(order);

        // 7. Clear cart items after order creation
        for (CartItem item : new ArrayList<>(cart.getItems())) {
            cart.removeItem(item);
        }

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);

        // 8. Convert saved Order into response DTO
        List<OrderItemResponse> itemResponses =
                savedOrder.getItems().stream()
                        .map(item -> new OrderItemResponse(
                                item.getProductId(),
                                item.getProductName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getSubtotal()
                        ))
                        .toList();

        return new OrderResponse(
                savedOrder.getId(),
                savedOrder.getUserId(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus().name(),
                savedOrder.getCreatedAt(),
                itemResponses
        );
    }

    // Existing learning-only method; keep it for now.
    @Transactional
    public Order createOrder(Order order) {
        for (OrderItem item : order.getItems()) {
            item.setOrder(order);
        }
        return orderRepository.save(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus newStatus) {

        // 1. Find the order
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        // 2. Identify the current state
        OrderState currentState =
                OrderStateFactory.getState(order.getStatus());

        // 3. Validate the transition
        if (!currentState.canTransitionTo(newStatus)) {
            throw new IllegalArgumentException(
                    "Invalid order status transition: "
                            + order.getStatus() + " -> " + newStatus
            );
        }

        // 4. Update the status
        order.setStatus(newStatus);

        // 5. Save the updated order
        Order savedOrder = orderRepository.save(order);

        // 6. Convert Order entity into response DTO
        List<OrderItemResponse> itemResponses =
                savedOrder.getItems().stream()
                        .map(item -> new OrderItemResponse(
                                item.getProductId(),
                                item.getProductName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getSubtotal()
                        ))
                        .toList();

        return new OrderResponse(
                savedOrder.getId(),
                savedOrder.getUserId(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus().name(),
                savedOrder.getCreatedAt(),
                itemResponses
        );
    }
}
