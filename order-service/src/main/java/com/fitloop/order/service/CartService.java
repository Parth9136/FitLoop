package com.fitloop.order.service;

import com.fitloop.order.client.CatalogueClient;
import com.fitloop.order.dto.OrderDtos.AddCartRequest;
import com.fitloop.order.dto.OrderDtos.CartItemResponse;
import com.fitloop.order.dto.OrderDtos.CartResponse;
import com.fitloop.order.model.CartItem;
import com.fitloop.order.repository.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartRepository;
    private final CatalogueClient catalogueClient;

    @Transactional
    public CartResponse addItem(Long userId, AddCartRequest request) {
        if (request.quantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        CatalogueClient.VariantInfo variant = catalogueClient.variant(request.variantId());
        if (variant.stockQuantity() < request.quantity()) {
            throw new IllegalStateException("Insufficient stock");
        }

        CartItem item = cartRepository.findByUserIdAndVariantId(userId, request.variantId())
                .orElseGet(CartItem::new);
        item.setUserId(userId);
        item.setVariantId(variant.id());
        item.setProductId(variant.productId());
        item.setProductName(variant.name());
        item.setImageUrl(variant.imageUrl());
        item.setSize(variant.size());
        item.setColour(variant.colour());
        item.setColourHex(variant.colourHex());
        item.setFitTendency(variant.fitTendency());
        item.setUnitPrice(variant.price());
        item.setQuantity(item.getId() == null ? request.quantity() : item.getQuantity() + request.quantity());
        cartRepository.save(item);

        return cart(userId);
    }

    @Transactional(readOnly = true)
    public CartResponse cart(Long userId) {
        List<CartItem> items = cartRepository.findByUserIdOrderByCreatedAtDesc(userId);
        BigDecimal total = items.stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items.stream().map(this::map).toList(), total);
    }

    @Transactional(readOnly = true)
    public List<CartItem> items(Long userId) {
        return cartRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void removeItem(Long userId, Long itemId) {
        CartItem item = cartRepository.findById(itemId)
                .filter(i -> i.getUserId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        cartRepository.delete(item);
    }

    @Transactional
    public void clear(Long userId) {
        cartRepository.deleteAll(cartRepository.findByUserIdOrderByCreatedAtDesc(userId));
    }

    private CartItemResponse map(CartItem item) {
        return new CartItemResponse(
                item.getId(),
                item.getVariantId(),
                item.getProductName(),
                item.getImageUrl(),
                item.getSize(),
                item.getColour(),
                item.getColourHex(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
        );
    }
}
