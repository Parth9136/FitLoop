package com.fitloop.returnguard.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity(name = "risk_evaluations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long returnRequestId;

    @Column(nullable = false)
    private Long userId;

    private int score;

    @Column(length = 1000)
    private String reasonCodesCsv;

    @Lob
    private String signalsJson;

    private String policyVersion;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
