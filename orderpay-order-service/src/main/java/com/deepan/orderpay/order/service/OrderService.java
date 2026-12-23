
package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.client.CatalogClient;
import com.deepan.orderpay.order.dto.*;
import com.deepan.orderpay.order.entity.*;
import com.deepan.orderpay.order.repository.CartRepository;
import com.deepan.orderpay.order.repository.OrderRepository;
import com.deepan.orderpay.order.state.OrderState;
import com.deepan.orderpay.order.state.OrderStateFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

//Kafka
import com.deepan.orderpay.order.event.OrderCreatedEvent;
import com.deepan.orderpay.order.producer.OrderEventProducer;

@Service
public class    OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CatalogClient catalogClient;
    private final PaymentCircuitBreakerService paymentCircuitBreakerService;
    private final OrderPersistenceService orderPersistenceService;
    private final OrderEventProducer orderEventProducer;

    public OrderService(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            CatalogClient catalogClient,
            PaymentCircuitBreakerService paymentCircuitBreakerService,
            OrderPersistenceService orderPersistenceService,
            OrderEventProducer orderEventProducer) {

        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.catalogClient = catalogClient;
        this.paymentCircuitBreakerService = paymentCircuitBreakerService;
        this.orderPersistenceService = orderPersistenceService;
        this.orderEventProducer = orderEventProducer;
    }

    // Place order and process payment
    public OrderResponse placeOrder(
            Long userId,
            String authorization,
            PaymentMethod paymentMethod) {

        List<ReservedStock> reservedStocks = new ArrayList<>();

        // 1. Find the customer's cart with its items
        Cart cart = cartRepository.findByUserIdWithItems(userId)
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

            // Fetch product details from Catalog Service
            ProductResponse product =
                    catalogClient.getProductById(
                            cartItem.getProductId(),
                            authorization
                    );

            // Calculate subtotal
            BigDecimal subtotal = product.price()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()));

            total = total.add(subtotal);

            // Reserve stock from Catalog Service
            catalogClient.reserveStock(
                    cartItem.getProductId(),
                    cartItem.getQuantity()
            );

            reservedStocks.add(
                    new ReservedStock(
                            cartItem.getProductId(),
                            cartItem.getQuantity()
                    )
            );

            // Create OrderItem snapshot
            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.id());
            orderItem.setProductName(product.name());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(product.price());
            orderItem.setSubtotal(subtotal);

            // Maintain both sides of the relationship
            order.addItem(orderItem);
        }

        // 5. Set final order amount
        order.setTotalAmount(total);

        // 6. Save order and its items
        Order savedOrder = orderPersistenceService.saveOrder(order);

        // 7. Prepare payment request
        PaymentRequest paymentRequest = new PaymentRequest();
        paymentRequest.setOrderId(savedOrder.getId());
        paymentRequest.setAmount(savedOrder.getTotalAmount());
        paymentRequest.setPaymentMethod(paymentMethod);

        // 8. Generate and persist idempotency key
        String idempotencyKey =
                "order-" + savedOrder.getId() + "-payment";

        savedOrder.setIdempotencyKey(idempotencyKey);
        savedOrder.setPaymentStatus(PaymentStatus.PENDING);

        orderPersistenceService.updateOrder(savedOrder);

        // 9. Call Payment Service through Circuit Breaker
        PaymentResponse paymentResponse =
                paymentCircuitBreakerService.processPayment(
                        paymentRequest,
                        idempotencyKey
                );

        // 10. Handle payment response
        if (paymentResponse.getStatus() == PaymentStatus.SUCCESS) {

            // 1. Update payment and order status in the database
            savedOrder = orderPersistenceService.updatePaymentDetails(
                    savedOrder.getId(),
                    PaymentStatus.SUCCESS,
                    OrderStatus.CONFIRMED
            );

            // 2. Create Kafka event
            OrderCreatedEvent event = new OrderCreatedEvent(
                    savedOrder.getId(),
                    savedOrder.getUserId(),
                    savedOrder.getTotalAmount(),
                    savedOrder.getStatus().name()
            );

            // 3. Publish event to Kafka
            orderEventProducer.publishOrderCreatedEvent(event);

        } else if (paymentResponse.getStatus() == PaymentStatus.FAILED) {

            // Record payment failure first
            orderPersistenceService.updatePaymentDetails(
                    savedOrder.getId(),
                    PaymentStatus.FAILED,
                    OrderStatus.CREATED
            );

            // Release all reserved stock
            for (ReservedStock reservedStock : reservedStocks) {
                catalogClient.releaseStock(
                        reservedStock.productId(),
                        reservedStock.quantity()
                );
            }

            // Cancel only after stock release succeeds
            orderPersistenceService.updateOrderStatus(
                    savedOrder.getId(),
                    OrderStatus.CANCELLED
            );

            savedOrder.setPaymentStatus(PaymentStatus.FAILED);
            savedOrder.setStatus(OrderStatus.CANCELLED);

        } else {

            throw new IllegalStateException(
                    "Unexpected payment status received"
            );
        }

        // 11. Clear cart after payment handling
        for (CartItem item : new ArrayList<>(cart.getItems())) {
            cart.removeItem(item);
        }

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);

        // 12. Convert Order into response DTO
        List<OrderItemResponse> itemResponses =
                order.getItems().stream()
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

    // Existing learning-only method
    @Transactional
    public Order createOrder(Order order) {

        for (OrderItem item : order.getItems()) {
            item.setOrder(order);
        }

        return orderRepository.save(order);
    }

    // Update order status using State Pattern
    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus newStatus) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Order not found"));

        OrderState currentState =
                OrderStateFactory.getState(order.getStatus());

        if (!currentState.canTransitionTo(newStatus)) {
            throw new IllegalArgumentException(
                    "Invalid order status transition: "
                            + order.getStatus() + " -> " + newStatus
            );
        }

        order.setStatus(newStatus);

        Order savedOrder = orderRepository.save(order);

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

    // Paginated order history
    @Transactional(readOnly = true)
    public Page<OrderHistoryResponse> getOrderHistory(
            Long userId,
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size <= 0 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }

        Sort sort = direction.equalsIgnoreCase("ASC")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Order> orders =
                orderRepository.findByUserId(userId, pageable);

        return orders.map(order -> new OrderHistoryResponse(
                order.getId(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getCreatedAt()
        ));
    }

    // Order status summary using Streams
    @Transactional(readOnly = true)
    public Map<String, OrderStatusSummaryResponse> getOrderStatusSummary(
            Long userId) {

        List<Order> orders = orderRepository.findAllByUserId(userId);

        Map<OrderStatus, List<Order>> groupedOrders =
                orders.stream()
                        .collect(Collectors.groupingBy(Order::getStatus));

        Map<String, OrderStatusSummaryResponse> summary =
                new java.util.HashMap<>();

        groupedOrders.forEach((status, statusOrders) -> {

            BigDecimal totalAmount = statusOrders.stream()
                    .map(Order::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            summary.put(
                    status.name(),
                    new OrderStatusSummaryResponse(
                            statusOrders.size(),
                            totalAmount
                    )
            );
        });

        return summary;
    }
}
