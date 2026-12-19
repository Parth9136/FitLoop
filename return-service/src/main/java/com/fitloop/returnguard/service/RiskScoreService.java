package com.fitloop.returnguard.service;

import com.fitloop.returnguard.client.OrderClient;
import com.fitloop.returnguard.client.TryOnClient;
import com.fitloop.returnguard.model.Decision;
import com.fitloop.returnguard.repository.InspectionRepository;
import com.fitloop.returnguard.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RiskScoreService {

    private final ReturnRequestRepository returnRepository;
    private final InspectionRepository inspectionRepository;
    private final OrderClient orderClient;

    @Value("${fitloop.return.policy-version:v3}")
    private String policyVersion;

    public Evaluation evaluate(RiskInput input) {
        List<String> reasons = new ArrayList<>();
        Map<String, Object> signals = new HashMap<>();
        int score = 0;

        long deliveredUnits = orderClient.deliveredUnits(input.userId());
        long priorReturns = returnRepository.countByUserId(input.userId());
        double returnRate = deliveredUnits == 0 ? 0 : (double) priorReturns / deliveredUnits;

        if (returnRate > 0.30) {
            score += 25;
            reasons.add("HIGH_RETURN_RATE");
        } else if (returnRate > 0.15) {
            score += 12;
            reasons.add("ELEVATED_RETURN_RATE");
        }

        if (priorReturns >= 3) {
            score += 18;
            reasons.add("REPEAT_RETURNER");
        }

        TryOnClient.SessionSummary tryOn = input.tryOn();
        List<String> sizesTried = tryOn == null || tryOn.sizesTried() == null
                ? List.of()
                : tryOn.sizesTried();
        List<String> scenesTried = tryOn == null || tryOn.scenesTried() == null
                ? List.of()
                : tryOn.scenesTried();

        if (sizesTried.size() >= 3) {
            score += 18;
            reasons.add("BRACKETING_DETECTED");
        } else if (sizesTried.size() == 2) {
            score += 8;
            reasons.add("TWO_SIZES_PREVIEWED");
        }

        if (tryOn == null) {
            score += 6;
            reasons.add("NO_TRYON_SESSION");
        } else {
            if (tryOn.recommendedSize() != null && tryOn.selectedSize() != null
                    && !tryOn.recommendedSize().equalsIgnoreCase(tryOn.selectedSize())) {
                score += 8;
                reasons.add("IGNORED_RECOMMENDED_SIZE");
            } else if (tryOn.recommendedSize() != null
                    && tryOn.recommendedSize().equalsIgnoreCase(tryOn.selectedSize())) {
                score -= 8;
                reasons.add("FOLLOWED_RECOMMENDATION");
            }
        }

        long inspectionIssues = inspectionRepository.countByUserIdAndConditionIn(
                input.userId(), List.of("WORN", "TAGS_REMOVED", "WASHED", "DAMAGED"));
        if (inspectionIssues > 0) {
            score += 15;
            reasons.add("PRIOR_INSPECTION_ISSUE");
        }

        LocalDateTime placedAt = input.order() == null ? null : input.order().createdAt();
        if (placedAt != null && Duration.between(placedAt, LocalDateTime.now()).toDays() <= 2
                && isWrongSize(input.reason())) {
            score += 10;
            reasons.add("QUICK_WRONG_SIZE_RETURN");
        }

        boolean festivalScene = scenesTried.stream().anyMatch(s -> s.equalsIgnoreCase("festival")
                || s.equalsIgnoreCase("wedding"))
                || input.sceneId() != null
                && (input.sceneId().equalsIgnoreCase("festival") || input.sceneId().equalsIgnoreCase("wedding"));
        int month = LocalDate.now().getMonthValue();
        if (festivalScene || month >= 10) {
            score += 8;
            reasons.add("FESTIVAL_SEASON_ORDER");
        }

        if (input.quantity() > 1) {
            score += 5;
            reasons.add("MULTI_UNIT_RETURN");
        }

        long deliveredVariantUnits = orderClient.deliveredUnitsForVariant(input.variantId());
        long wrongSizeComplaints = wrongSizeComplaints(input.variantId());
        double fitComplaintRate = deliveredVariantUnits == 0
                ? 0
                : (double) wrongSizeComplaints / deliveredVariantUnits;

        if (fitComplaintRate > 0.20) {
            score -= 20;
            reasons.add("PRODUCT_FIT_ISSUE_DETECTED");
        } else if (fitComplaintRate > 0.10) {
            score -= 8;
            reasons.add("ELEVATED_SKU_FIT_COMPLAINTS");
        }

        long previousExchanges = returnRepository.countByUserIdAndDecision(input.userId(), Decision.EXCHANGE_FIRST);
        if (previousExchanges > 0) {
            score -= 12;
            reasons.add("EXCHANGE_ACCEPTED_HISTORY");
        }

        score = Math.max(0, Math.min(100, score));
        Decision decision = decide(score, fitComplaintRate);

        signals.put("priorReturns", priorReturns);
        signals.put("deliveredUnits", deliveredUnits);
        signals.put("returnRate", round(returnRate));
        signals.put("sizesTried", sizesTried);
        signals.put("scenesTried", scenesTried);
        signals.put("tryOnUsed", tryOn != null);
        signals.put("recommendedSize", tryOn == null ? null : tryOn.recommendedSize());
        signals.put("selectedSize", tryOn == null ? null : tryOn.selectedSize());
        signals.put("fitComplaintRate", round(fitComplaintRate));
        signals.put("priorInspectionIssues", inspectionIssues);
        signals.put("previousExchanges", previousExchanges);

        return new Evaluation(score, reasons, signals, fitComplaintRate, decision, policyVersion);
    }

    private long wrongSizeComplaints(Long variantId) {
        return returnRepository.countByVariantIdAndReason(variantId, "WRONG_SIZE")
                + returnRepository.countByVariantIdAndReason(variantId, "TOO_SMALL")
                + returnRepository.countByVariantIdAndReason(variantId, "TOO_LARGE");
    }

    private Decision decide(int score, double fitComplaintRate) {
        if (fitComplaintRate > 0.20) return Decision.PRODUCT_FIT_ISSUE;
        if (score >= 85) return Decision.RED;
        if (score >= 65) return Decision.MANUAL_REVIEW;
        if (score >= 40) return Decision.AMBER;
        if (score >= 25) return Decision.EXCHANGE_FIRST;
        return Decision.GREEN;
    }

    private boolean isWrongSize(String reason) {
        if (reason == null) return false;
        String normalized = reason.toUpperCase();
        return normalized.contains("SIZE") || normalized.equals("TOO_SMALL") || normalized.equals("TOO_LARGE");
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public record RiskInput(
            Long userId,
            Long variantId,
            int quantity,
            String reason,
            String sceneId,
            OrderClient.OrderView order,
            TryOnClient.SessionSummary tryOn
    ) {
    }

    public record Evaluation(
            int score,
            List<String> reasonCodes,
            Map<String, Object> signals,
            double fitComplaintRate,
            Decision decision,
            String policyVersion
    ) {
    }
}
