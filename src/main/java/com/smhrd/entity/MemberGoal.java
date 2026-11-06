package com.smhrd.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "member_goal",
       indexes = @Index(name = "idx_goal_member_status", columnList = "member_id, goal_status"))
public class MemberGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "goal_id")
    private Long goalId;                         // 목표 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "goal_type", nullable = false, length = 20)
    private String goalType;                     // 운동 목표

    @Column(name = "goal_status", nullable = false, length = 20)
    @ColumnDefault("'IN_PROGRESS'")
    private String goalStatus = "IN_PROGRESS";   // IN_PROGRESS/ENDED/COMPLETED

    @Column(name = "target_weight", nullable = false, precision = 5, scale = 1)
    private BigDecimal targetWeight;             // 목표 체중

    @Column(name = "target_muscle_mass", precision = 5, scale = 1)
    private BigDecimal targetMuscleMass;         // 목표 골격근량

    @Column(name = "target_body_fat_mass", precision = 5, scale = 1)
    private BigDecimal targetBodyFatMass;        // 목표 체지방량

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;                // 목표일

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;                 // 목표 시작일

    @Column(name = "start_weight", nullable = false, precision = 5, scale = 1)
    private BigDecimal startWeight;              // 시작 체중

    @Column(name = "start_muscle_mass", precision = 5, scale = 1)
    private BigDecimal startMuscleMass;          // 시작 골격근량

    @Column(name = "start_body_fat_mass", precision = 5, scale = 1)
    private BigDecimal startBodyFatMass;         // 시작 체지방량

    @Column(name = "ended_at")
    private LocalDate endedAt;                   // 종료/완료일

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;             // 수정일
}