package com.fitloop.returnguard.repository;

import com.fitloop.returnguard.model.OutboxEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReturnOutboxRepository extends JpaRepository<OutboxEvent, Long> {
    Page<OutboxEvent> findByPublishedAtIsNullOrderByCreatedAtAsc(Pageable pageable);
}
