package com.smhrd.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "body_composition",
       uniqueConstraints = @UniqueConstraint(name = "uk_body_member_date", columnNames = {"member_id", "input_date"}))
public class BodyComposition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "body_id")
    private Long bodyId;                         // 체성분 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(nullable = false, precision = 5, scale = 1)
    private BigDecimal weight;                   // 체중

    @Column(name = "skeletal_muscle_mass", nullable = false, precision = 5, scale = 1)
    private BigDecimal skeletalMuscleMass;       // 골격근량

    @Column(name = "body_fat_mass", nullable = false, precision = 5, scale = 1)
    private BigDecimal bodyFatMass;              // 체지방량

    @Column(name = "basal_metabolic_rate", nullable = false)
    private Integer basalMetabolicRate;          // 기초대사량

    @Column(precision = 4, scale = 1)
    private BigDecimal bmi;                      // BMI

    @Column(name = "body_water", precision = 5, scale = 1)
    private BigDecimal bodyWater;                // 체수분량

    @Column(name = "visceral_fat_level")
    private Byte visceralFatLevel;               // 내장지방레벨

    @Column(name = "abdominal_fat_rate", precision = 4, scale = 2)
    private BigDecimal abdominalFatRate;         // 복부지방률

    @Column(name = "input_method", nullable = false, length = 20)
    private String inputMethod;                  // 입력 방식

    @Column(name = "input_date", nullable = false)
    private LocalDate inputDate;                 // 입력일

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;             // 저장 시각 (지난 날짜 입력 판별, 옛 데이터는 NULL)

    /** 처음 저장할 때 저장 시각을 넣는다. (@CreationTimestamp를 쓰면 Hibernate가 칸을 NOT NULL로 만들어서 기존 행이 있는 표에 칸 추가가 실패함) */
    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}