package com.fitloop.tryon.service;

import com.fitloop.tryon.dto.TryOnDtos.SizeRecommendation;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SizeConfidenceService {

    private static final List<String> ORDER = List.of("XS", "S", "M", "L", "XL", "XXL");

    public SizeRecommendation recommend(String requestedSize, String fitTendency) {
        String fit = fitTendency == null ? "TRUE_TO_SIZE" : fitTendency.toUpperCase();
        int index = Math.max(0, ORDER.indexOf(requestedSize == null ? "M" : requestedSize));
        List<String> reasons = new ArrayList<>();
        String recommended;
        double confidence;

        switch (fit) {
            case "RUNS_SMALL" -> {
                recommended = ORDER.get(Math.min(index + 1, ORDER.size() - 1));
                confidence = 0.74;
                reasons.add("This SKU tends to run small");
                reasons.add("Customers with similar profiles usually size up");
            }
            case "RUNS_LARGE" -> {
                recommended = ORDER.get(Math.max(index - 1, 0));
                confidence = 0.71;
                reasons.add("This SKU has a relaxed fit");
                reasons.add("Size down for a sharper silhouette");
            }
            default -> {
                recommended = ORDER.get(index);
                confidence = 0.88;
                reasons.add("This SKU is true to size");
                reasons.add("Your selected size matches the size chart");
            }
        }
        return new SizeRecommendation(requestedSize, recommended, confidence, reasons);
    }
}
