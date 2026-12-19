package com.fitloop.avatar.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity(name = "photo_consents")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Consent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    private boolean storageConsent;
    private boolean tryOnConsent;
    private boolean sharingConsent;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime revokedAt;
}
