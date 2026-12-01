package com.smhrd.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 챌린지 참여. 날짜별 인증은 저장하지 않고 meal_log/exercise_log/body_composition에서 계산
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "challenge_member",
       uniqueConstraints = @UniqueConstraint(name = "uk_challenge_member", columnNames = {"challenge_id", "member_id"}),
       indexes = @Index(name = "idx_chmember_member_status", columnList = "member_id, status"))
public class ChallengeMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "participation_id")
    private Long participationId;                // 참여 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Challenge challenge;                 // 챌린지

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 참여 회원

    @Column(nullable = false, length = 20)
    @ColumnDefault("'JOINED'")
    private String status = "JOINED";            // JOINED/ACHIEVED/FAILED/QUIT/CLOSED(12/1 진행 중에 운영 종료)

    @CreationTimestamp
    @Column(name = "joined_at", nullable = false, updatable = false)
    private LocalDateTime joinedAt;              // 참여일

    @Column(name = "ended_at")
    private LocalDate endedAt;                   // 달성/실패 판정일 또는 그만둔 날
}
