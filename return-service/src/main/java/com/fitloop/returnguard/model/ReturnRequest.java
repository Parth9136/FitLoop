package com.fitloop.returnguard.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity(name = "return_requests")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String requestNumber;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long orderId;

    private String orderNumber;

    @Column(nullable = false)
    private Long orderItemId;

    @Column(nullable = false)
    private Long variantId;

    private String productName;

    private String size;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReturnStatus status;

    @Enumerated(EnumType.STRING)
    private Decision decision;

    private int riskScore;

    @Column(length = 1000)
    private String reasonCodesCsv;

    private String policyVersion;

    private Long tryOnSessionId;

    private String recommendedSize;

    private String orderedSize;

    private int previewsGenerated;

    @Column(precision = 10, scale = 2)
    private BigDecimal requestedRefundAmount;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
