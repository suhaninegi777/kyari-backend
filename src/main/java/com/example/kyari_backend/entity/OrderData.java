package com.example.kyari_backend.entity;

import com.example.kyari_backend.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders", indexes = {
        @Index(columnList = "customer_id"),
        @Index(columnList = "delivery_boy_id"),
        @Index(columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class OrderData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderCode;// Jaise KY-1042

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id")
    private User customer;

    @ManyToOne
    @JoinColumn(name = "delivery_boy_id")
    private User deliveryBoy;// Shuru mein null rahega jab tak Admin assign na kare

    @Column(nullable = false, length = 500)
    private String deliveryAddress;

    @Column(nullable = false)
    private String customerMobile;

    @Column(nullable = false)
    private BigDecimal subtotalInr;

    @Column(nullable = false)
    private BigDecimal deliveryFeeInr;

    @Column(nullable = false)
    private BigDecimal discountInr = BigDecimal.ZERO;// Phase 3 Coupons ke liye ready

    @Column(nullable = false)
    private BigDecimal totalInr;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PLACED;

    private String deliveryOtpHash;// Encrypted OTP (Delivery confirm karne ke liye)

    public String DeliveryOtp;

    private boolean otpVerified = false;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<OrderItem> items = new ArrayList<>();

    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL)
    private Payment payment;

    private LocalDateTime createdAt = LocalDateTime.now();
}

