
package com.deepan.orderpay.order.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CartResponse(
        Long cartId,
        Long userId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<CartItemResponse> items
) {
}
