package com.fitloop.returnguard.repository;

import com.fitloop.returnguard.model.Inspection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {
    Optional<Inspection> findByReturnRequestId(Long returnRequestId);

    long countByUserIdAndConditionIn(Long userId, List<String> conditions);
}
