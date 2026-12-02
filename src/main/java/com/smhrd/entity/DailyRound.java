package com.smhrd.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 12/2 데일리 도장판 한 판. 회원이 고른 시작일부터 30일 (끝나는 날 = 시작일 + 29일).
// 진행 중(또는 시작 전)인 판이 있으면 새 판을 만들 수 없다 → 시작일은 진행 중에 못 바꾼다.
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "daily_round")
public class DailyRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "round_id")
    private Long roundId;                        // 판 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;                 // 회원이 고른 시작일

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;             // 시작하기 누른 시각

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
