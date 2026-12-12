
package com.deepan.orderpay.order.controller;

import com.deepan.orderpay.order.dto.CartResponse;
import com.deepan.orderpay.order.service.CartService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/{userId}")
    public CartResponse getCart(@PathVariable Long userId) {
        return cartService.getCart(userId);
    }

    @PostMapping("/{userId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponse addItem(
            @PathVariable Long userId,
            @RequestParam Long productId,
            @RequestParam Integer quantity) {
        return cartService.addItem(userId, productId, quantity);
    }

    @PatchMapping("/{userId}/items/{productId}")
    public CartResponse updateItemQuantity(
            @PathVariable Long userId,
            @PathVariable Long productId,
            @RequestParam Integer quantity) {
        return cartService.updateItemQuantity(
                userId, productId, quantity
        );
    }

    @DeleteMapping("/{userId}/items/{productId}")
    public CartResponse removeItem(
            @PathVariable Long userId,
            @PathVariable Long productId) {
        return cartService.removeItem(userId, productId);
    }
}
