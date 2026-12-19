package com.fitloop.catalogue.controller;

import com.fitloop.catalogue.dto.CatalogueDtos.ProductResponse;
import com.fitloop.catalogue.dto.CatalogueDtos.VariantResponse;
import com.fitloop.catalogue.dto.CatalogueDtos.SizeChartResponse;
import com.fitloop.catalogue.model.Product;
import com.fitloop.catalogue.model.ProductVariant;
import com.fitloop.catalogue.model.SizeChart;
import com.fitloop.catalogue.repository.ProductRepository;
import com.fitloop.catalogue.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
        return productRepository.findById(id)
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
