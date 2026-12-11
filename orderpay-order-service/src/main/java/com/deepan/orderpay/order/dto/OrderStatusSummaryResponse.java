package com.deepan.orderpay.order.dto;

import java.math.BigDecimal;

public record OrderStatusSummaryResponse(
        long totalOrders,
        BigDecimal totalAmount
) {
}