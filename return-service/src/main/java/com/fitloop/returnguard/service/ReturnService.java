package com.fitloop.returnguard.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitloop.returnguard.client.OrderClient;
import com.fitloop.returnguard.client.TryOnClient;
import com.fitloop.returnguard.dto.ReturnDtos.AuditResponse;
import com.fitloop.returnguard.dto.ReturnDtos.CreateReturnRequest;
import com.fitloop.returnguard.dto.ReturnDtos.InspectionRequest;
import com.fitloop.returnguard.dto.ReturnDtos.RefundRequest;
import com.fitloop.returnguard.dto.ReturnDtos.RefundResponse;
import com.fitloop.returnguard.dto.ReturnDtos.ReviewRequest;
import com.fitloop.returnguard.dto.ReturnDtos.ReturnResponse;
import com.fitloop.returnguard.model.*;
import com.fitloop.returnguard.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReturnService {

    private static final List<ReturnStatus> CLOSED_STATUSES =
            List.of(ReturnStatus.REJECTED, ReturnStatus.CANCELLED, ReturnStatus.COMPLETED);
    private static final Set<String> OPS_ROLES = Set.of("ADMIN", "SUPPORT", "WAREHOUSE_INSPECTOR");
    private static final Set<String> BAD_CONDITIONS =
            Set.of("WORN", "WASHED", "DAMAGED", "STAINED", "PERFUME");

    private final ReturnRequestRepository returnRepository;
    private final RiskEvaluationRepository riskRepository;
    private final InspectionRepository inspectionRepository;
    private final RefundRepository refundRepository;
    private final AuditEventRepository auditRepository;
    private final ReturnOutboxRepository outboxRepository;
    private final OrderClient orderClient;
    private final TryOnClient tryOnClient;
    private final RiskScoreService riskScoreService;
    private final ObjectMapper objectMapper;

    @Value("${fitloop.kafka.return-events-topic:return.events}")
    private String returnEventsTopic;

    @Value("${fitloop.kafka.refund-events-topic:refund.events}")
    private String refundEventsTopic;

    @Value("${fitloop.return.demo-allow-ops-actions:true}")
    private boolean demoAllowOpsActions;

    @Transactional
    public ReturnResponse create(Long userId, CreateReturnRequest request) {
        if (request.quantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        String reason = request.reason() == null || request.reason().isBlank()
                ? "NOT_SPECIFIED"
                : request.reason().trim().toUpperCase().replace(' ', '_');

        OrderClient.OrderView order = orderClient.order(request.orderId(), userId);
        if (!Set.of("DELIVERED", "COMPLETED").contains(order.status())) {
            throw new IllegalStateException("Only delivered orders can be returned");
        }

        OrderClient.ItemView item = order.items().stream()
                .filter(i -> i.id().equals(request.orderItemId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Order item not found in this order"));

        List<ReturnRequest> active = returnRepository
                .findByOrderItemIdAndStatusNotIn(item.id(), CLOSED_STATUSES);
        if (!active.isEmpty()) {
            throw new IllegalStateException("An active return already exists for this item");
        }
        int activeQuantity = active.stream().mapToInt(ReturnRequest::getQuantity).sum();
        if (activeQuantity + request.quantity() > item.quantity()) {
            throw new IllegalStateException("Requested quantity exceeds purchased quantity");
        }
        if (request.quantity() > item.quantity() - item.returnedQuantity()) {
            throw new IllegalStateException("Requested quantity exceeds returnable quantity");
        }

        TryOnClient.SessionSummary tryOn = tryOnClient.summary(order.tryOnSessionId());
        RiskScoreService.Evaluation evaluation = riskScoreService.evaluate(new RiskScoreService.RiskInput(
                userId,
                item.variantId(),
                request.quantity(),
                reason,
                request.sceneId(),
                order,
                tryOn
        ));

        ReturnRequest entity = new ReturnRequest();
        entity.setRequestNumber("RET-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        entity.setUserId(userId);
        entity.setOrderId(order.id());
        entity.setOrderNumber(order.orderNumber());
        entity.setOrderItemId(item.id());
        entity.setVariantId(item.variantId());
        entity.setProductName(item.productName());
        entity.setSize(item.size());
        entity.setQuantity(request.quantity());
        entity.setReason(reason);
        entity.setDecision(evaluation.decision());
        entity.setRiskScore(evaluation.score());
        entity.setReasonCodesCsv(String.join("|", evaluation.reasonCodes()));
        entity.setPolicyVersion(evaluation.policyVersion());
        entity.setTryOnSessionId(order.tryOnSessionId());
        entity.setRecommendedSize(tryOn == null ? order.recommendedSize() : tryOn.recommendedSize());
        entity.setOrderedSize(item.size());
        entity.setPreviewsGenerated(tryOn == null ? 0 : tryOn.previewsGenerated());
        entity.setRequestedRefundAmount(item.unitPrice().multiply(BigDecimal.valueOf(request.quantity())));
        entity.setStatus(initialStatus(evaluation.decision()));

        ReturnRequest saved = returnRepository.saveAndFlush(entity);
        saveRiskEvaluation(saved, evaluation);
        orderClient.markReturned(item.id(), request.quantity());

        audit(saved.getId(), userId, "RETURN_REQUESTED", null, saved.getStatus().name(), reason);
        saveOutbox(saved, "ReturnRequested", returnEventsTopic, Map.of(
                "returnId", saved.getId(),
                "decision", saved.getDecision().name(),
                "riskScore", saved.getRiskScore()
        ));
        saveOutbox(saved, "ReturnRiskScored", returnEventsTopic, Map.of(
                "returnId", saved.getId(),
                "score", saved.getRiskScore(),
                "reasonCodes", evaluation.reasonCodes(),
                "signals", evaluation.signals()
        ));

        if (saved.getStatus() == ReturnStatus.APPROVED) {
            issueRefund(saved, userId, "refund-" + saved.getRequestNumber());
        }
        return map(saved);
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> mine(Long userId) {
        return returnRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public ReturnResponse get(Long userId, Long returnId) {
        return map(owned(userId, returnId));
    }

    @Transactional(readOnly = true)
    public List<AuditResponse> auditTrail(Long userId, Long returnId) {
        ReturnRequest entity = owned(userId, returnId);
        return auditRepository.findByReturnRequestIdOrderByCreatedAtAsc(entity.getId()).stream()
                .map(event -> new AuditResponse(
                        event.getAction(),
                        event.getBeforeStatus(),
                        event.getAfterStatus(),
                        event.getDetail(),
                        event.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public ReturnResponse exchange(Long userId, Long returnId) {
        ReturnRequest entity = owned(userId, returnId);
        if (entity.getStatus() != ReturnStatus.EXCHANGE_OFFERED) {
            throw new IllegalStateException("This return is not waiting for an exchange decision");
        }
        ReturnStatus before = entity.getStatus();
        entity.setStatus(ReturnStatus.COMPLETED);
        ReturnRequest saved = returnRepository.save(entity);
        audit(saved.getId(), userId, "EXCHANGE_ACCEPTED", before.name(), saved.getStatus().name(), null);
        saveOutbox(saved, "ExchangeAccepted", returnEventsTopic, Map.of("returnId", saved.getId()));
        return map(saved);
    }

    @Transactional
    public RefundResponse refund(Long userId, Long returnId, RefundRequest request) {
        ReturnRequest entity = owned(userId, returnId);
        String key = request == null || request.idempotencyKey() == null || request.idempotencyKey().isBlank()
                ? "refund-" + entity.getRequestNumber()
                : request.idempotencyKey();
        return issueRefund(entity, userId, key);
    }

    @Transactional
    public ReturnResponse inspect(Long userId, List<String> roles, Long returnId, InspectionRequest request) {
        requireOps(roles);
        ReturnRequest entity = returnRepository.findById(returnId)
                .orElseThrow(() -> new IllegalArgumentException("Return request not found"));

        if (Set.of(ReturnStatus.COMPLETED, ReturnStatus.REJECTED, ReturnStatus.CANCELLED)
                .contains(entity.getStatus())) {
            throw new IllegalStateException("This return is already closed");
        }

        String tags = request.tagsStatus() == null ? "UNKNOWN" : request.tagsStatus().trim().toUpperCase();
        String condition = request.condition() == null ? "UNKNOWN" : request.condition().trim().toUpperCase();
        boolean passed = tags.equals("TAGS_ATTACHED")
                && !BAD_CONDITIONS.contains(condition)
                && request.skuMatch();

        Inspection inspection = new Inspection();
        inspection.setReturnRequestId(entity.getId());
        inspection.setUserId(entity.getUserId());
        inspection.setTagsStatus(tags);
        inspection.setCondition(condition);
        inspection.setSkuMatch(request.skuMatch());
        inspection.setEvidenceUrlsCsv(request.evidenceUrls() == null
                ? "" : String.join("|", request.evidenceUrls()));
        inspection.setInspectorId(userId);
        inspection.setPassed(passed);
        inspectionRepository.save(inspection);

        ReturnStatus before = entity.getStatus();
        if (!passed) {
            entity.setStatus(ReturnStatus.REJECTED);
            audit(entity.getId(), userId, "INSPECTION_FAILED", before.name(), entity.getStatus().name(),
                    tags + "/" + condition);
            saveOutbox(entity, "ReturnRejected", returnEventsTopic, Map.of(
                    "returnId", entity.getId(),
                    "reason", "INSPECTION_FAILED"
            ));
        } else {
            entity.setStatus(ReturnStatus.REFUND_INITIATED);
            audit(entity.getId(), userId, "INSPECTION_PASSED", before.name(), entity.getStatus().name(), null);
            saveOutbox(entity, "ReturnInspected", returnEventsTopic, Map.of("returnId", entity.getId()));
            issueRefund(entity, userId, "refund-" + entity.getRequestNumber());
        }
        return map(returnRepository.save(entity));
    }

    @Transactional
    public ReturnResponse review(Long userId, List<String> roles, Long returnId, ReviewRequest request) {
        requireOps(roles);
        ReturnRequest entity = returnRepository.findById(returnId)
                .orElseThrow(() -> new IllegalArgumentException("Return request not found"));
        if (entity.getStatus() != ReturnStatus.MANUAL_REVIEW) {
            throw new IllegalStateException("This return is not in manual review");
        }

        ReturnStatus before = entity.getStatus();
        if (request.approve()) {
            entity.setStatus(ReturnStatus.APPROVED);
            audit(entity.getId(), userId, "MANUAL_REVIEW_APPROVED", before.name(), entity.getStatus().name(),
                    request.note());
            saveOutbox(entity, "ReturnApproved", returnEventsTopic, Map.of("returnId", entity.getId()));
            issueRefund(entity, userId, "refund-" + entity.getRequestNumber());
        } else {
            entity.setStatus(ReturnStatus.REJECTED);
            audit(entity.getId(), userId, "MANUAL_REVIEW_REJECTED", before.name(), entity.getStatus().name(),
                    request.note());
            saveOutbox(entity, "ReturnRejected", returnEventsTopic, Map.of("returnId", entity.getId()));
        }
        return map(returnRepository.save(entity));
    }

    private RefundResponse issueRefund(ReturnRequest entity, Long userId, String idempotencyKey) {
        Refund existing = refundRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) {
            return map(existing);
        }

        if (!Set.of(ReturnStatus.APPROVED, ReturnStatus.REFUND_INITIATED, ReturnStatus.RECEIVED,
                ReturnStatus.INSPECTED).contains(entity.getStatus())) {
            throw new IllegalStateException("Refund is not allowed for this return status");
        }

        Refund refund = new Refund();
        refund.setReturnRequestId(entity.getId());
        refund.setIdempotencyKey(idempotencyKey);
        refund.setAmount(entity.getRequestedRefundAmount());
        refund.setMode("ORIGINAL_PAYMENT_METHOD");
        refund.setGatewayRefundId("mock_rf_" + UUID.randomUUID().toString().substring(0, 10));
        refund.setStatus("COMPLETED");
        Refund saved = refundRepository.saveAndFlush(refund);

        ReturnStatus before = entity.getStatus();
        entity.setStatus(ReturnStatus.COMPLETED);
        returnRepository.save(entity);
        audit(entity.getId(), userId, "REFUND_COMPLETED", before.name(), entity.getStatus().name(),
                idempotencyKey);
        saveOutbox(entity, "RefundCompleted", refundEventsTopic, Map.of(
                "returnId", entity.getId(),
                "refundId", saved.getId(),
                "amount", saved.getAmount()
        ));
        return map(saved);
    }

    private ReturnStatus initialStatus(Decision decision) {
        return switch (decision) {
            case GREEN, PRODUCT_FIT_ISSUE -> ReturnStatus.APPROVED;
            case EXCHANGE_FIRST -> ReturnStatus.EXCHANGE_OFFERED;
            case AMBER -> ReturnStatus.PICKUP_SCHEDULED;
            case MANUAL_REVIEW -> ReturnStatus.MANUAL_REVIEW;
            case RED -> ReturnStatus.REJECTED;
        };
    }

    private void saveRiskEvaluation(ReturnRequest request, RiskScoreService.Evaluation evaluation) {
        RiskEvaluation entity = new RiskEvaluation();
        entity.setReturnRequestId(request.getId());
        entity.setUserId(request.getUserId());
        entity.setScore(evaluation.score());
        entity.setReasonCodesCsv(String.join("|", evaluation.reasonCodes()));
        entity.setPolicyVersion(evaluation.policyVersion());
        try {
            entity.setSignalsJson(objectMapper.writeValueAsString(evaluation.signals()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize risk signals", ex);
        }
        riskRepository.save(entity);
    }

    private void audit(Long returnId, Long actorId, String action, String before, String after, String detail) {
        AuditEvent event = new AuditEvent();
        event.setReturnRequestId(returnId);
        event.setActorId(actorId);
        event.setAction(action);
        event.setBeforeStatus(before);
        event.setAfterStatus(after);
        event.setDetail(detail);
        auditRepository.save(event);
    }

    private void saveOutbox(ReturnRequest request, String eventType, String topic, Map<String, Object> payload) {
        Map<String, Object> body = new HashMap<>(payload);
        body.put("eventId", UUID.randomUUID().toString());
        body.put("eventType", eventType);
        body.put("userId", request.getUserId());
        body.put("occurredAt", LocalDateTime.now().toString());

        OutboxEvent event = new OutboxEvent();
        event.setAggregateId(String.valueOf(request.getId()));
        event.setTopic(topic);
        event.setEventType(eventType);
        try {
            event.setPayload(objectMapper.writeValueAsString(body));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize return event", ex);
        }
        outboxRepository.save(event);
    }

    private ReturnRequest owned(Long userId, Long returnId) {
        return returnRepository.findById(returnId)
                .filter(r -> r.getUserId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Return request not found"));
    }

    private void requireOps(List<String> roles) {
        if (demoAllowOpsActions) return;
        if (roles == null || roles.stream().noneMatch(OPS_ROLES::contains)) {
            throw new IllegalStateException("Only operations staff can perform this action");
        }
    }

    private ReturnResponse map(ReturnRequest entity) {
        List<String> reasonCodes = entity.getReasonCodesCsv() == null
                ? List.of()
                : Arrays.stream(entity.getReasonCodesCsv().split("\\|"))
                        .filter(s -> !s.isBlank())
                        .toList();
        return new ReturnResponse(
                entity.getId(),
                entity.getRequestNumber(),
                entity.getUserId(),
                entity.getOrderId(),
                entity.getOrderNumber(),
                entity.getOrderItemId(),
                entity.getVariantId(),
                entity.getProductName(),
                entity.getSize(),
                entity.getQuantity(),
                entity.getReason(),
                entity.getStatus(),
                entity.getDecision(),
                entity.getRiskScore(),
                reasonCodes,
                entity.getPolicyVersion(),
                entity.getTryOnSessionId(),
                entity.getRequestedRefundAmount(),
                entity.getCreatedAt()
        );
    }

    private RefundResponse map(Refund refund) {
        return new RefundResponse(
                refund.getId(),
                refund.getReturnRequestId(),
                refund.getAmount(),
                refund.getMode(),
                refund.getStatus(),
                refund.getGatewayRefundId()
        );
    }
}
