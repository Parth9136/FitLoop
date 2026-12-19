package com.fitloop.avatar.repository;

import com.fitloop.avatar.model.Consent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConsentRepository extends JpaRepository<Consent, Long> {
    Optional<Consent> findByIdAndUserIdAndRevokedAtIsNull(Long id, Long userId);
    List<Consent> findByUserIdOrderByCreatedAtDesc(Long userId);
}
