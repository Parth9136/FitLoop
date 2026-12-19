package com.fitloop.returnguard.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity(name = "return_audit_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long returnRequestId;

    private Long actorId;

    @Column(nullable = false)
    private String action;

    private String beforeStatus;

    private String afterStatus;

    @Column(length = 500)
    private String detail;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
