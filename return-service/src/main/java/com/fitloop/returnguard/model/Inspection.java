package com.fitloop.returnguard.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity(name = "return_inspections")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long returnRequestId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String tagsStatus;

    @Column(nullable = false)
    private String condition;

    private boolean skuMatch;

    @Column(length = 1000)
    private String evidenceUrlsCsv;

    private Long inspectorId;

    private boolean passed;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
