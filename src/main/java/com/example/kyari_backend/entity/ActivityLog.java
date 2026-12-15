package com.example.kyari_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "activity_logs",
        indexes = @Index(columnList = "createdAt")
)
@Getter
@Setter
@NoArgsConstructor
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long actorId;

    private String actorEmail;

    private String actorRole;

    private String action;

    private String targetType;

    private String targetId;

    private String details;

    private LocalDateTime createdAt = LocalDateTime.now();
}

