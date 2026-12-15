package com.example.kyari_backend.repository;

import com.example.kyari_backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// NotificationRepository.java
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndIsReadFalse(Long userId);
}
