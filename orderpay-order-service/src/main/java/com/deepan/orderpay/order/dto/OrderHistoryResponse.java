package com.deepan.orderpay.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderHistoryResponse(
        Long orderId,
        BigDecimal totalAmount,
        String status,
        LocalDateTime createdAt
) {}
