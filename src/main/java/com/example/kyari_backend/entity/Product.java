package com.example.kyari_backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Data
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private BigDecimal priceInr;

    private BigDecimal mrpInr;

    private Integer offerPercent = 0;

    @Column(nullable = false)
    private String unitLabel;

    private String description;

    @Column(columnDefinition = "TEXT")
    private String imageUrl;

    @Column(nullable = false)
    private Integer stockQty = 50;

    @Column(nullable = false)
    private Integer lowStockThreshold = 10;

    private boolean available = true;

    @Version
    private Long version;
}
