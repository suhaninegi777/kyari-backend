package com.example.kyari_backend.repository;

import com.example.kyari_backend.entity.OrderData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<OrderData, Long> {
    List<OrderData> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<OrderData> findByDeliveryBoyIdOrderByCreatedAtDesc(Long deliveryBoyId);
    Page<OrderData> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
