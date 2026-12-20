package com.fitloop.avatar.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity(name = "avatars")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Avatar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    private int version;

    private boolean active;

    private boolean deleted;

    private Long consentId;

    // User body profile for fit/coverage estimation
    private Integer heightCm;
    private Integer weightKg;
    private String fitPreference; // SLIM, REGULAR, LOOSE

    @OneToMany(mappedBy = "avatar", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AvatarPhoto> photos = new ArrayList<>();

    @CreationTimestamp
    private LocalDateTime createdAt;
}
