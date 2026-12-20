package com.fitloop.catalogue.controller;

import com.fitloop.catalogue.dto.CatalogueDtos.ProductResponse;
import com.fitloop.catalogue.dto.CatalogueDtos.StockDecrementRequest;
import com.fitloop.catalogue.dto.CatalogueDtos.VariantResponse;
import com.fitloop.catalogue.dto.CatalogueDtos.SizeChartResponse;
import com.fitloop.catalogue.model.Product;
import com.fitloop.catalogue.model.ProductVariant;
import com.fitloop.catalogue.model.SizeChart;
import com.fitloop.catalogue.repository.ProductRepository;
import com.fitloop.catalogue.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class CatalogueController {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;

    @GetMapping
    public List<ProductResponse> list() {
        return productRepository.findByActiveTrue().stream()
                .map(this::map)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> get(@PathVariable Long id) {
        return productRepository.findDetailById(id)
                .filter(Product::getActive)
                .map(p -> ResponseEntity.ok(map(p)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/variants")
    public List<VariantResponse> variants(@PathVariable Long id) {
        return variantRepository.findByProductId(id).stream()
                .map(this::map)
                .toList();
    }

    @GetMapping("/variants/{variantId}")
    public ResponseEntity<VariantResponse> variant(@PathVariable Long variantId) {
        return variantRepository.findById(variantId)
                .map(v -> ResponseEntity.ok(map(v)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/variants/{variantId}/decrement")
    @Transactional
    public Map<String, Object> decrementStock(
            @PathVariable Long variantId,
            @RequestBody StockDecrementRequest request) {
        if (request.quantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        ProductVariant variant = variantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> new IllegalArgumentException("Variant not found"));
        int available = variant.getStockQuantity() == null ? 0 : variant.getStockQuantity();
        if (available < request.quantity()) {
            throw new IllegalStateException("Insufficient stock");
        }
        variant.setStockQuantity(available - request.quantity());
        variantRepository.save(variant);
        return Map.of(
                "variantId", variantId,
                "remainingQuantity", variant.getStockQuantity()
        );
    }

    private ProductResponse map(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getDescription(),
                product.getImageUrl(),
                product.getVariants().stream().map(this::map).toList()
        );
    }

    private VariantResponse map(ProductVariant variant) {
        return new VariantResponse(
                variant.getId(),
                variant.getProduct().getId(),
                variant.getSize(),
                variant.getColour(),
                variant.getColourHex(),
                variant.getPrice(),
                variant.getStockQuantity(),
                map(variant.getSizeChart())
        );
    }

    private SizeChartResponse map(SizeChart chart) {
        if (chart == null) {
            return null;
        }
        return new SizeChartResponse(
                chart.getId(),
                chart.getFitTendency(),
                chart.getChestReferenceCm(),
                chart.getWaistReferenceCm(),
                chart.getLengthReferenceCm(),
                chart.getNote()
        );
    }
}
