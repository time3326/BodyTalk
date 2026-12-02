package com.smhrd.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 데일리 기록 챌린지 인증. 회원이 '오늘 인증하기'를 누른 날마다 1줄 (회원+날짜 중복 불가)
// 인증 카드는 이 줄에 남긴 그날 값(끼니 수·운동 분·체성분 여부)으로 다시 그린다.
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "daily_check",
       uniqueConstraints = @UniqueConstraint(name = "uk_daily_check_member_date", columnNames = {"member_id", "check_date"}))
public class DailyCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "check_id")
    private Long checkId;                        // 인증 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "check_date", nullable = false)
    private LocalDate checkDate;                 // 인증한 날짜

    @Column(name = "meal_count", nullable = false)
    private Integer mealCount = 0;               // 그날 식단 끼니 수 (아침·점심·저녁·간식 종류 수)

    @Column(name = "exercise_min", nullable = false)
    private Integer exerciseMin = 0;             // 그날 운동 시간(분) 합

    @Column(name = "body_measured", nullable = false)
    private Boolean bodyMeasured = false;        // 그날 체성분 기록 여부

    @Column(name = "avatar_no")
    private Integer avatarNo;                    // 12/2 도장판: 그날 찍힌 내 만두 번호(1~20). NULL이면 지금 내 만두로 보여 줌

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;             // 인증 누른 시각

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
