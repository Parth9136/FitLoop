package com.fitloop.order.service;

import com.fitloop.order.client.CatalogueClient;
import com.fitloop.order.dto.OrderDtos.CheckoutRequest;
import com.fitloop.order.dto.OrderDtos.OrderItemResponse;
import com.fitloop.order.dto.OrderDtos.OrderResponse;
import com.fitloop.order.model.CartItem;
import com.fitloop.order.model.OrderEntity;
import com.fitloop.order.model.OrderItem;
import com.fitloop.order.model.OrderStatus;
import com.fitloop.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(
            OrderStatus.CREATED, Set.of(OrderStatus.PAID, OrderStatus.CANCELLED),
            OrderStatus.PAID, Set.of(OrderStatus.PACKED, OrderStatus.CANCELLED),
            OrderStatus.PACKED, Set.of(OrderStatus.SHIPPED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private static final Set<String> OPS_ROLES = Set.of("ADMIN", "SUPPORT", "WAREHOUSE_INSPECTOR");

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final CatalogueClient catalogueClient;

    @Value("${fitloop.order.demo-allow-customer-delivery:true}")
    private boolean demoAllowCustomerDelivery;

    @Transactional
    public OrderResponse checkout(Long userId, CheckoutRequest request) {
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key is required");
        }

        OrderEntity existing = orderRepository
                .findByUserIdAndIdempotencyKey(userId, request.idempotencyKey())
                .orElse(null);
        if (existing != null) {
            return map(existing);
        }

        List<CartItem> cartItems = cartService.items(userId);
        if (cartItems.isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        for (CartItem item : cartItems) {
            CatalogueClient.VariantInfo current = catalogueClient.variant(item.getVariantId());
            if (current.stockQuantity() < item.getQuantity()) {
                throw new IllegalStateException("Insufficient stock for " + item.getProductName());
            }
        }

        OrderEntity order = new OrderEntity();
        order.setUserId(userId);
        order.setOrderNumber("FL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setStatus(OrderStatus.CREATED);
        order.setIdempotencyKey(request.idempotencyKey());
        order.setTryOnSessionId(request.tryOnSessionId());
        order.setRecommendedSize(request.recommendedSize());
        order.setTotalAmount(BigDecimal.ZERO);

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            catalogueClient.decrementStock(item.getVariantId(), item.getQuantity());

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setVariantId(item.getVariantId());
            orderItem.setProductId(item.getProductId());
            orderItem.setProductName(item.getProductName());
            orderItem.setImageUrl(item.getImageUrl());
            orderItem.setSize(item.getSize());
            orderItem.setColour(item.getColour());
            orderItem.setColourHex(item.getColourHex());
            orderItem.setFitTendency(item.getFitTendency());
            orderItem.setUnitPrice(item.getUnitPrice());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setReturnedQuantity(0);
            order.getItems().add(orderItem);

            total = total.add(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        order.setTotalAmount(total);
        OrderEntity saved = orderRepository.saveAndFlush(order);
        cartService.clear(userId);
        return map(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse findForUser(Long userId, Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .map(this::map)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listForUser(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus target, List<String> roles) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        Set<OrderStatus> allowed = ALLOWED.getOrDefault(order.getStatus(), Set.of());
        if (!allowed.contains(target)) {
            throw new IllegalStateException("Cannot move order from " + order.getStatus() + " to " + target);
        }

        boolean privileged = roles.stream().anyMatch(OPS_ROLES::contains);
        if (target != OrderStatus.CANCELLED && !privileged && !demoAllowCustomerDelivery) {
            throw new IllegalStateException("Only operations staff can advance this order");
        }

        order.setStatus(target);
        return map(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public long deliveredUnits(Long userId) {
        return orderRepository.findByStatusIn(List.of(OrderStatus.DELIVERED, OrderStatus.COMPLETED))
                .stream()
                .filter(order -> order.getUserId().equals(userId))
                .flatMap(order -> order.getItems().stream())
                .mapToInt(OrderItem::getQuantity)
                .sum();
    }

    @Transactional(readOnly = true)
    public long deliveredUnitsForVariant(Long variantId) {
        return orderRepository.findByStatusIn(List.of(OrderStatus.DELIVERED, OrderStatus.COMPLETED))
                .stream()
                .flatMap(order -> order.getItems().stream())
                .filter(item -> item.getVariantId().equals(variantId))
                .mapToInt(OrderItem::getQuantity)
                .sum();
    }

    @Transactional
    public void incrementReturnedQuantity(Long orderItemId, int quantity) {
        OrderItem item = orderRepository.findAll().stream()
                .flatMap(order -> order.getItems().stream())
                .filter(i -> i.getId().equals(orderItemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Order item not found"));

        if (quantity <= 0 || quantity > item.getReturnableQuantity()) {
            throw new IllegalStateException("Invalid returned quantity");
        }
        item.setReturnedQuantity(item.getReturnedQuantity() + quantity);
        orderRepository.flush();
    }

    private OrderResponse map(OrderEntity order) {
        List<OrderItemResponse> items = order.getItems().stream().map(item -> new OrderItemResponse(
                item.getId(),
                item.getVariantId(),
                item.getProductId(),
                item.getProductName(),
                item.getImageUrl(),
                item.getSize(),
                item.getColour(),
                item.getColourHex(),
                item.getFitTendency(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getReturnedQuantity(),
                item.getReturnableQuantity()
        )).toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getTryOnSessionId(),
                order.getRecommendedSize(),
                order.getCreatedAt(),
                items
        );
    }
}
