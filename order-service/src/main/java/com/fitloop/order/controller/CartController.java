package com.fitloop.order.controller;

import com.fitloop.order.dto.OrderDtos.AddCartRequest;
import com.fitloop.order.dto.OrderDtos.CartResponse;
import com.fitloop.order.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping("/items")
    public CartResponse add(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @Valid @RequestBody AddCartRequest request) {
        return cartService.addItem(userId, request);
    }

    @GetMapping
    public CartResponse get(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return cartService.cart(userId);
    }

    @DeleteMapping("/items/{itemId}")
    public CartResponse remove(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long itemId) {
        cartService.removeItem(userId, itemId);
        return cartService.cart(userId);
    }
}
