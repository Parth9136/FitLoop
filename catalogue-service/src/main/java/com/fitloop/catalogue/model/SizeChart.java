package com.fitloop.catalogue.model;

import jakarta.persistence.*;
import lombok.*;

@Entity(name = "size_charts")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SizeChart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fitTendency; // TRUE_TO_SIZE | RUNS_SMALL | RUNS_LARGE

    private Integer chestReferenceCm;
    private Integer waistReferenceCm;
    private Integer lengthReferenceCm;

    @Column(length = 500)
    private String note;
}
