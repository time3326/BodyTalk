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
@Table(name = "exercise_log",
       indexes = @Index(name = "idx_exlog_member_date", columnList = "member_id, log_date"))
public class ExerciseLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;                          // 기록 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private ExerciseDb exercise;                 // 운동 (삭제되면 NULL)

    @Column(name = "exercise_name", nullable = false, length = 100)
    private String exerciseName;                 // 운동 이름(스냅샷)

    private Byte sets;                           // 세트

    private Short reps;                          // 횟수

    @Column(name = "weight_kg", precision = 5, scale = 1)
    private BigDecimal weightKg;                 // 무게

    @Column(name = "duration_min")
    private Short durationMin;                   // 운동 시간

    @Column(name = "calories_burned", nullable = false, precision = 7, scale = 1)
    private BigDecimal caloriesBurned;           // 소모 칼로리

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;                   // 운동일

    @Column(name = "input_method", nullable = false, length = 20)
    private String inputMethod;                  // 입력 방식

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;             // 저장 시각 (지난 날짜 입력 판별, 옛 데이터는 NULL)

    /** 처음 저장할 때 저장 시각을 넣는다. (@CreationTimestamp를 쓰면 Hibernate가 칸을 NOT NULL로 만들어서 기존 행이 있는 표에 칸 추가가 실패함) */
    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}