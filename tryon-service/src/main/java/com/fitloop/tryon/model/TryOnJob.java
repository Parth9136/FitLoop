package com.fitloop.tryon.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity(name = "tryon_jobs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TryOnJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long avatarId;

    @Column(nullable = false)
    private Long productVariantId;

    @Column(nullable = false)
    private String size;

    private String sceneId;

    private String colourHex;

    private String fitTendency;

    private String garmentImageUrl;
    private String productCategory;
    private String productName;
    private Integer userHeightCm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status = JobStatus.PENDING;

    private String previewUrl;

    private Double confidence;

    private String recommendation;

    private String reasonsCsv;

    private String errorMessage;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
