package com.fitloop.catalogue.dto;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogueDtos {

    private CatalogueDtos() {
    }

    public record SizeChartResponse(
            Long id,
            String fitTendency,
            Integer chestReferenceCm,
            Integer waistReferenceCm,
            Integer lengthReferenceCm,
            String note
    ) {
    }

    public record VariantResponse(
            Long id,
            Long productId,
            String size,
            String colour,
            String colourHex,
            BigDecimal price,
            Integer stockQuantity,
            SizeChartResponse sizeChart
    ) {
    }

    public record StockDecrementRequest(int quantity) {
    }

    public record ProductResponse(
            Long id,
            String name,
            String category,
            String description,
            String imageUrl,
            List<VariantResponse> variants
    ) {
    }
}
