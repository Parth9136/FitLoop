package com.fitloop.order.controller;

import com.fitloop.order.dto.OrderDtos.CheckoutRequest;
import com.fitloop.order.dto.OrderDtos.OrderResponse;
import com.fitloop.order.dto.OrderDtos.ReturnedQuantityRequest;
import com.fitloop.order.dto.OrderDtos.StatusUpdateRequest;
import com.fitloop.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(userId, request);
    }

    @GetMapping
    public List<OrderResponse> mine(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return orderService.listForUser(userId);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long orderId) {
        return orderService.findForUser(userId, orderId);
    }

    @PostMapping("/{orderId}/status")
    public OrderResponse updateStatus(
            @RequestHeader(value = "X-User-Roles", defaultValue = "CUSTOMER") String rolesCsv,
            @PathVariable Long orderId,
            @Valid @RequestBody StatusUpdateRequest request) {
        List<String> roles = Arrays.stream(rolesCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        return orderService.updateStatus(orderId, request.status(), roles);
    }

    @GetMapping("/internal/users/{userId}/delivered-units")
    public Map<String, Long> deliveredUnits(@PathVariable Long userId) {
        return Map.of("deliveredUnits", orderService.deliveredUnits(userId));
    }

    @GetMapping("/internal/variants/{variantId}/delivered-units")
    public Map<String, Long> deliveredVariantUnits(@PathVariable Long variantId) {
        return Map.of("deliveredUnits", orderService.deliveredUnitsForVariant(variantId));
    }

    @PostMapping("/internal/items/{itemId}/returned")
    public Map<String, String> markReturned(
            @PathVariable Long itemId,
            @Valid @RequestBody ReturnedQuantityRequest request) {
        orderService.incrementReturnedQuantity(itemId, request.quantity());
        return Map.of("status", "updated");
    }
}
