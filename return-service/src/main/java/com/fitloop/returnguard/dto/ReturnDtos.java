package com.fitloop.returnguard.dto;

import com.fitloop.returnguard.model.Decision;
import com.fitloop.returnguard.model.ReturnStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ReturnDtos {

    private ReturnDtos() {
    }

    public record CreateReturnRequest(
            Long orderId,
            Long orderItemId,
            int quantity,
            String reason,
            String sceneId
    ) {
    }

    public record RiskView(
            int score,
            Decision decision,
            List<String> reasonCodes,
            String policyVersion
    ) {
    }

    public record ReturnResponse(
            Long id,
            String requestNumber,
            Long userId,
            Long orderId,
            String orderNumber,
            Long orderItemId,
            Long variantId,
            String productName,
            String size,
            int quantity,
            String reason,
            ReturnStatus status,
            Decision decision,
            int riskScore,
            List<String> reasonCodes,
            String policyVersion,
            Long tryOnSessionId,
            BigDecimal requestedRefundAmount,
            LocalDateTime createdAt
    ) {
    }

    public record InspectionRequest(
            String tagsStatus,
            String condition,
            boolean skuMatch,
            List<String> evidenceUrls
    ) {
    }

    public record ReviewRequest(boolean approve, String note) {
    }

    public record RefundRequest(String idempotencyKey) {
    }

    public record RefundResponse(
            Long id,
            Long returnRequestId,
            BigDecimal amount,
            String mode,
            String status,
            String gatewayRefundId
    ) {
    }

    public record AuditResponse(
            String action,
            String beforeStatus,
            String afterStatus,
            String detail,
            LocalDateTime createdAt
    ) {
    }
}
