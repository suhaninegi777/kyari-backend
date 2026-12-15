package com.example.kyari_backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "order_cancellations")
@Getter
@Setter
@NoArgsConstructor
public class OrderCancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(optional = false)
    @JoinColumn(name = "order_id")
    private OrderData order;

    private String cancelledByEmail;

    private String cancelledByRole;

    private String reason;

    private BigDecimal refundAmountInr;

    private String refundStatus;

    private LocalDateTime createdAt = LocalDateTime.now();
}
