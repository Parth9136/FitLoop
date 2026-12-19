package com.fitloop.returnguard.repository;

import com.fitloop.returnguard.model.RiskEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RiskEvaluationRepository extends JpaRepository<RiskEvaluation, Long> {
    Optional<RiskEvaluation> findByReturnRequestId(Long returnRequestId);
}
