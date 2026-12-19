package com.fitloop.returnguard.repository;

import com.fitloop.returnguard.model.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    List<AuditEvent> findByReturnRequestIdOrderByCreatedAtAsc(Long returnRequestId);
}
