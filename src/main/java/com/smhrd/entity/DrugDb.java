package com.smhrd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "drug_db")
public class DrugDb {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "drug_id")
    private Integer drugId;                      // 약 번호

    @Column(name = "drug_name", nullable = false, length = 100)
    private String drugName;                     // 약 이름

    @Column(length = 100)
    private String ingredient;                   // 성분명

    @Column(columnDefinition = "TEXT")
    private String caution;                      // 주의사항

    @Column(name = "diet_guide", columnDefinition = "TEXT")
    private String dietGuide;                    // 식단 안내

    @Column(name = "exercise_guide", columnDefinition = "TEXT")
    private String exerciseGuide;                // 운동 안내

    @Column(length = 200)
    private String source;                       // 자료 출처
}