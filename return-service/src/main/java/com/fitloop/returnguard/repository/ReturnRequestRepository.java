package com.fitloop.returnguard.repository;

import com.fitloop.returnguard.model.Decision;
import com.fitloop.returnguard.model.ReturnRequest;
import com.fitloop.returnguard.model.ReturnStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {
    List<ReturnRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ReturnRequest> findByOrderItemIdAndStatusNotIn(Long orderItemId, List<ReturnStatus> statuses);

    long countByUserId(Long userId);

    long countByUserIdAndDecision(Long userId, Decision decision);

    long countByVariantIdAndReason(Long variantId, String reason);
}
