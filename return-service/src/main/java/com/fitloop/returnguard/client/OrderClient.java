package com.fitloop.returnguard.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(@Value("${fitloop.order.base-url:http://localhost:8083}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }

    public OrderView order(Long orderId, Long userId) {
        OrderView view = restClient.get()
                .uri("/api/orders/{id}", orderId)
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .body(OrderView.class);
        if (view == null) {
            throw new IllegalStateException("Order service returned an empty response");
        }
        return view;
    }

    public void markReturned(Long orderItemId, int quantity) {
        restClient.post()
                .uri("/api/orders/internal/items/{id}/returned", orderItemId)
                .body(Map.of("quantity", quantity))
                .retrieve()
                .toBodilessEntity();
    }

    public long deliveredUnits(Long userId) {
        Map<?, ?> response = restClient.get()
                .uri("/api/orders/internal/users/{userId}/delivered-units", userId)
                .retrieve()
                .body(Map.class);
        Object value = response == null ? null : response.get("deliveredUnits");
        return value instanceof Number number ? number.longValue() : 0L;
    }

    public long deliveredUnitsForVariant(Long variantId) {
        Map<?, ?> response = restClient.get()
                .uri("/api/orders/internal/variants/{variantId}/delivered-units", variantId)
                .retrieve()
                .body(Map.class);
        Object value = response == null ? null : response.get("deliveredUnits");
        return value instanceof Number number ? number.longValue() : 0L;
    }

    public record OrderView(
            Long id,
            String orderNumber,
            Long userId,
            String status,
            BigDecimal totalAmount,
            Long tryOnSessionId,
            String recommendedSize,
            LocalDateTime createdAt,
            List<ItemView> items
    ) {
    }

    public record ItemView(
            Long id,
            Long variantId,
            Long productId,
            String productName,
            String imageUrl,
            String size,
            String colour,
            String colourHex,
            BigDecimal unitPrice,
            int quantity,
            int returnedQuantity,
            String fitTendency
    ) {
    }
}
