package com.example.kyari_backend.entity;

import com.example.kyari_backend.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "order_status_history",
        indexes = @Index(columnList = "order_id")
)
@Getter
@Setter
@NoArgsConstructor
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "order_id")
    private OrderData order;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private String changedByEmail;

    private String changedByRole;

    private String remarks;

    private LocalDateTime changedAt = LocalDateTime.now();
}

