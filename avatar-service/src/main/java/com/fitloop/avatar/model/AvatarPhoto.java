package com.fitloop.avatar.model;

import jakarta.persistence.*;
import lombok.*;

@Entity(name = "avatar_photos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvatarPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avatar_id", nullable = false)
    private Avatar avatar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ViewType viewType;

    @Column(nullable = false)
    private String objectKey;

    private Integer poseQualityScore;
}
