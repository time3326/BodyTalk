package com.smhrd.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 운영자가 여는 챌린지. 모집 전/모집중/진행중/종료는 recruit_start_date·start_date·end_date로 계산 (상태 칸 따로 안 둠)
// 모집 기간 = recruit_start_date ~ start_date 전날. 모집중일 때만 참여 신청 가능
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "challenge",
       indexes = @Index(name = "idx_challenge_period", columnList = "start_date, end_date"))
public class Challenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "challenge_id")
    private Long challengeId;                    // 챌린지 번호

    @Column(nullable = false, length = 100)
    private String title;                        // 제목 (예: 14일 식단 기록 챌린지)

    @Column(nullable = false, length = 300)
    private String description;                  // 설명

    @Column(name = "verify_type", nullable = false, length = 20)
    private String verifyType;                   // DIET/EXERCISE/BODY (어떤 기록으로 자동 인증)

    @Column(name = "rule_type", nullable = false, length = 20)
    private String ruleType;                     // TOTAL_DAYS(기간 중 N일) / WEEKLY(매주 N회, 모든 주 충족)

    @Column(name = "required_count", nullable = false)
    private Integer requiredCount;               // TOTAL_DAYS면 12(일), WEEKLY면 3(회/주)

    @Column(name = "recruit_start_date")
    private LocalDate recruitStartDate;          // 모집 시작일 (비어 있으면 시작 전까지 언제든 모집중)

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;                 // 시작일 (진행 시작, 이 전날 모집 마감)

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;                   // 종료일

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Member createdBy;                    // 개설 관리자 (삭제되면 NULL)

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;             // 개설일
}
