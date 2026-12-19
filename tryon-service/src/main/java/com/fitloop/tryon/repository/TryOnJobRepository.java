package com.fitloop.tryon.repository;

import com.fitloop.tryon.model.TryOnJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TryOnJobRepository extends JpaRepository<TryOnJob, Long> {
    List<TryOnJob> findByUserIdOrderByCreatedAtDesc(Long userId);
}
