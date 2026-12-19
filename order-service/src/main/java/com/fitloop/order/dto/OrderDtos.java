package com.fitloop.order.dto;

import com.fitloop.order.model.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record AddCartRequest(Long variantId, int quantity) {
    }

    public record CartItemResponse(
            Long id,
            Long variantId,
            String productName,
            String imageUrl,
            String size,
            String colour,
            String colourHex,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
    }

    public record CartResponse(List<CartItemResponse> items, BigDecimal total) {
    }

    public record CheckoutRequest(
            String idempotencyKey,
            Long tryOnSessionId,
            String recommendedSize
    ) {
    }

    public record OrderItemResponse(
            Long id,
            Long variantId,
            Long productId,
            String productName,
            String imageUrl,
            String size,
            String colour,
            String colourHex,
            String fitTendency,
            BigDecimal unitPrice,
            int quantity,
            int returnedQuantity,
            int returnableQuantity
    ) {
    }

    public record OrderResponse(
            Long id,
            String orderNumber,
            OrderStatus status,
            BigDecimal totalAmount,
            Long tryOnSessionId,
            String recommendedSize,
            LocalDateTime createdAt,
            List<OrderItemResponse> items
    ) {
    }

    public record StatusUpdateRequest(OrderStatus status) {
    }

    public record ReturnedQuantityRequest(int quantity) {
    }
}
