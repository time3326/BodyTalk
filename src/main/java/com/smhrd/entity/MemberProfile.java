package com.smhrd.entity;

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

    @Column(name = "weekly_workout_count", nullable = false)
    private Byte weeklyWorkoutCount;             // 주 운동횟수

    @Column(name = "daily_meal_count", nullable = false)
    private Byte dailyMealCount;                 // 하루 끼니

    @Column(name = "activity_level", nullable = false, length = 20)
    private String activityLevel;                // 활동량

    @Column(name = "has_equipment", nullable = false, columnDefinition = "TINYINT(1)")
    @ColumnDefault("0")
    private boolean hasEquipment = false;        // 운동기구 보유 여부

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;             // 수정일
}