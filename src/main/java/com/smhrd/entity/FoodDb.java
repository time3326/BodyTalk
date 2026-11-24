package com.smhrd.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "food_db", uniqueConstraints = @UniqueConstraint(name = "uk_food_name", columnNames = "food_name"))
public class FoodDb {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "food_id")
    private Integer foodId;                      // 음식 번호

    @Column(name = "food_name", nullable = false, length = 150)
    private String foodName;                     // 음식 이름

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal calories;                 // 칼로리

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal carbs;                    // 탄수화물

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal protein;                  // 단백질

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal fat;                      // 지방

    @Column(precision = 7, scale = 2)
    private BigDecimal sugar;                    // 당류

    @Column(name = "saturated_fat", precision = 7, scale = 2)
    private BigDecimal saturatedFat;             // 포화지방

    @Column(precision = 9, scale = 2)
    private BigDecimal sodium;                   // 나트륨

    @Column(name = "serving_size_g", nullable = false, precision = 7, scale = 1)
    private BigDecimal servingSizeG;             // 영양성분 기준량 (100g/100ml 기준)

    @Column(name = "serving_unit", nullable = false, length = 10)
    @ColumnDefault("'g'")
    private String servingUnit = "g";            // 기준량 단위 (g / ml)

    @Column(name = "portion_size", precision = 7, scale = 1)
    private BigDecimal portionSize;              // 1인분 용량 (기준량 단위와 동일, 예: 150 → 150g)

    @Column(name = "food_category", nullable = false, length = 30)
    private String foodCategory;                 // 음식 분류

    // 1=금지 / 0=괜찮음 / NULL=모름 (NULL 허용이라 primitive boolean이 아닌 Boolean 사용)
    @Column(name = "avoid_for_diet_drug", columnDefinition = "TINYINT(1)")
    private Boolean avoidForDietDrug;            // 다이어트약 복용 시 피할 음식

    @Column(name = "avoid_reason", length = 250)
    private String avoidReason;                  // 피해야 하는 사유

    @Column(length = 200)
    private String source;                       // 자료 출처

    // 먹을 수 있는 끼니 태그 (쉼표로 연결, 예: "BREAKFAST,LUNCH,SNACK")
    // 값: BREAKFAST(아침) / LUNCH(점심) / DINNER(저녁) / SNACK(간식)
    // 빈 값 = 추천 제외(소스·주류 등). 이미 있는 DB엔 NULL 가능
    @Column(name = "meal_types", length = 60)
    private String mealTypes;                    // 끼니 태그

    // 추천 목표 태그: DIET(다이어트) / MUSCLE(운동·탄탄한 몸) / BOTH(둘 다)
    // NULL = 추천하지 않음 (먹은 음식 기록·칼로리 계산용으로만 사용)
    @Column(name = "rec_goal", length = 10)
    private String recGoal;                      // 추천 목표 태그
}
