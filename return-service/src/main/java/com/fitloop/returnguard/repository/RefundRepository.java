package com.fitloop.returnguard.repository;

import com.fitloop.returnguard.model.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    Optional<Refund> findByIdempotencyKey(String idempotencyKey);
    Optional<Refund> findByReturnRequestId(Long returnRequestId);
}
