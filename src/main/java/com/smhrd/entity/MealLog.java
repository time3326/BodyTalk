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
@Table(name = "meal_log",
       indexes = @Index(name = "idx_meal_member_date", columnList = "member_id, log_date"))
public class MealLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;                          // 기록 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private FoodDb food;                         // 음식 (삭제되면 NULL)

    @Column(name = "food_name", nullable = false, length = 150)
    private String foodName;                     // 음식 이름(스냅샷)

    @Column(name = "meal_type", nullable = false, length = 10)
    private String mealType;                     // 식사 유형

    @Column(precision = 4, scale = 1)
    private BigDecimal servings;                 // 인분

    @Column(name = "piece_count", precision = 5, scale = 1)
    private BigDecimal pieceCount;               // 개수

    @Column(precision = 7, scale = 1)            // ★ NULL 허용
    private BigDecimal calories;                 // 섭취 칼로리

    @Column(precision = 6, scale = 1)
    private BigDecimal carbs;                    // 탄수화물

    @Column(precision = 6, scale = 1)
    private BigDecimal protein;                  // 단백질

    @Column(precision = 6, scale = 1)
    private BigDecimal fat;                      // 지방

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;                   // 식사일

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