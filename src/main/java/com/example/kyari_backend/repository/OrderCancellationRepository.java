package com.example.kyari_backend.repository;

import com.example.kyari_backend.entity.OrderCancellation;
import org.springframework.data.jpa.repository.JpaRepository;

// OrderCancellationRepository.java
public interface OrderCancellationRepository extends JpaRepository<OrderCancellation, Long> {
}
