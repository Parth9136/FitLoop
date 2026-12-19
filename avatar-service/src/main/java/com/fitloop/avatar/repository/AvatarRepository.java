package com.fitloop.avatar.repository;

import com.fitloop.avatar.model.Avatar;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AvatarRepository extends JpaRepository<Avatar, Long> {
    Optional<Avatar> findByUserIdAndActiveTrueAndDeletedFalse(Long userId);
    List<Avatar> findByUserIdAndDeletedFalseOrderByVersionDesc(Long userId);
}
