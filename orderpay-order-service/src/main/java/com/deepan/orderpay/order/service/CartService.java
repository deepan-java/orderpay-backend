
package com.deepan.orderpay.order.service;

import com.deepan.orderpay.order.dto.CartItemResponse;
import com.deepan.orderpay.order.dto.CartResponse;
import com.deepan.orderpay.order.entity.Cart;
import com.deepan.orderpay.order.entity.CartItem;
import com.deepan.orderpay.order.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CartService {

    private final CartRepository cartRepository;

    public CartService(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }


    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Cart not found")
                );
        return toResponse(cart);
    }


    @Transactional
    public CartResponse  addItem(Long userId, Long productId, Integer quantity) {

        // 1. Validate input
        if (userId == null || userId <= 0 ||
                productId == null || productId <= 0 ||
                quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "User ID, product ID and quantity must be positive"
            );
        }

        // 2. Find the user's cart, or create one
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setUserId(userId);
                    return newCart;
                });

        // 3. Check whether this product already exists in the cart
        CartItem existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {

            // 4. Product exists: increase its quantity
            existingItem.setQuantity(
                    existingItem.getQuantity() + quantity
            );

        } else {

            // 5. Product does not exist: create a new cart item
            CartItem newItem = new CartItem();
            newItem.setProductId(productId);
            newItem.setQuantity(quantity);

            cart.addItem(newItem);
        }

        // 6. Update the cart modification time
        cart.setUpdatedAt(LocalDateTime.now());

        // 7. Save the cart and its items
        Cart savedCart = cartRepository.save(cart);
        return toResponse(savedCart);
    }


    @Transactional
    public CartResponse  updateItemQuantity(
            Long userId,
            Long productId,
            Integer quantity) {

        // 1. Validate the requested quantity
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        // 2. Find the user's cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Cart not found")
                );

        // 3. Find the product inside the cart
        CartItem item = cart.getItems().stream()
                .filter(cartItem ->
                        cartItem.getProductId().equals(productId)
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Product not found in cart"
                        )
                );

        // 4. Replace the existing quantity
        item.setQuantity(quantity);

        // 5. Update modification time
        cart.setUpdatedAt(LocalDateTime.now());

        // 6. Save the updated cart
        Cart savedCart = cartRepository.save(cart);
        return toResponse(savedCart);
    }


    @Transactional
    public CartResponse  removeItem(Long userId, Long productId) {

        // 1. Find the user's cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Cart not found")
                );

        // 2. Find the product inside the cart
        CartItem item = cart.getItems().stream()
                .filter(cartItem ->
                        cartItem.getProductId().equals(productId)
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Product not found in cart"
                        )
                );

        // 3. Remove the item from the cart
        cart.removeItem(item);

        // 4. Update modification time
        cart.setUpdatedAt(LocalDateTime.now());

        // 5. Save the cart
        Cart savedCart = cartRepository.save(cart);
        return toResponse(savedCart);
    }

    private CartResponse toResponse(Cart cart) {

        List<CartItemResponse> items = cart.getItems()
                .stream()
                .map(item -> new CartItemResponse(
                        item.getProductId(),
                        item.getQuantity()
                ))
                .collect(Collectors.toList());

        return new CartResponse(
                cart.getId(),
                cart.getUserId(),
                cart.getCreatedAt(),
                cart.getUpdatedAt(),
                items
        );
    }

}
