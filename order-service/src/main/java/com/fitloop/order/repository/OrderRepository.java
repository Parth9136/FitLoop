package com.fitloop.order.repository;

import com.fitloop.order.model.OrderEntity;
import com.fitloop.order.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    List<OrderEntity> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<OrderEntity> findByIdAndUserId(Long id, Long userId);
    Optional<OrderEntity> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);
    List<OrderEntity> findByStatusIn(List<OrderStatus> statuses);
}
