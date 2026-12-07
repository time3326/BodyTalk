package com.smhrd.entity;

import java.time.LocalDateTime;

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
@Table(name = "member_profile")
public class MemberProfile {

    @Id
    @Column(name = "member_id", length = 50)
    private String memberId;                     // 회원 ID (member와 1:1 공유 PK)

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "member_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;

    @Column(name = "coaching_scope", length = 20)
    private String coachingScope;                // 코칭 범위: BOTH(식단+운동)/DIET(식단만)/EXERCISE(운동만), 미선택 시 null

    @Column(name = "weekly_workout_count")
    private Byte weeklyWorkoutCount;             // 주 운동횟수 (운동 안 하면 null)

    @Column(name = "daily_meal_count")
    private Byte dailyMealCount;                 // 하루 끼니 (미입력 시 null)

    @Column(name = "activity_level", length = 20)
    private String activityLevel;                // 활동량 (미입력 시 null)

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;             // 수정일
  
}