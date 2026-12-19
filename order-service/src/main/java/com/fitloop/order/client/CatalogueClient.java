package com.fitloop.order.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class CatalogueClient {

    private final RestClient restClient;

    public CatalogueClient(@Value("${fitloop.catalogue.base-url:http://localhost:8081}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }

    public VariantInfo variant(Long variantId) {
        VariantResponse variant = restClient.get()
                .uri("/api/products/variants/{id}", variantId)
                .retrieve()
                .body(VariantResponse.class);

        if (variant == null) {
            throw new IllegalStateException("Catalogue did not return the requested variant");
        }

        ProductInfo product = restClient.get()
                .uri("/api/products/{id}", variant.productId())
                .retrieve()
                .body(ProductInfo.class);

        if (product == null) {
            throw new IllegalStateException("Catalogue did not return the product");
        }

        String fit = variant.sizeChart() == null || variant.sizeChart().fitTendency() == null
                ? "TRUE_TO_SIZE"
                : variant.sizeChart().fitTendency();

        return new VariantInfo(
                variant.id(),
                variant.productId(),
                product.name(),
                product.imageUrl(),
                product.category(),
                variant.size(),
                variant.colour(),
                variant.colourHex(),
                variant.price(),
                variant.stockQuantity() == null ? 0 : variant.stockQuantity(),
                fit
        );
    }

    public int decrementStock(Long variantId, int quantity) {
        Map<?, ?> response = restClient.post()
                .uri("/api/products/variants/{id}/decrement", variantId)
                .body(Map.of("quantity", quantity))
                .retrieve()
                .body(Map.class);

        Object remaining = response == null ? null : response.get("remainingQuantity");
        if (!(remaining instanceof Number number)) {
            throw new IllegalStateException("Catalogue did not confirm the stock decrement");
        }
        return number.intValue();
    }

    public record VariantInfo(
            Long id,
            Long productId,
            String name,
            String imageUrl,
            String category,
            String size,
            String colour,
            String colourHex,
            java.math.BigDecimal price,
            int stockQuantity,
            String fitTendency
    ) {
    }

    private record SizeChartInfo(String fitTendency) {
    }

    private record VariantResponse(
            Long id,
            Long productId,
            String size,
            String colour,
            String colourHex,
            java.math.BigDecimal price,
            Integer stockQuantity,
            SizeChartInfo sizeChart
    ) {
    }

    private record ProductInfo(Long id, String name, String category, String imageUrl) {
    }
}
