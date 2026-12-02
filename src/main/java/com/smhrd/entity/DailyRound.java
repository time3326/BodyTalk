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

    // 12/2 도장 만두: 이 판에서 찍을 만두 (null이면 프로필 만두 member.avatar_no). 바꿔도 프로필 만두는 그대로
    @Column(name = "stamp_avatar")
    private Integer stampAvatar;

    // 12/2 10·20·30번째 도장에 붙인 스페셜 만두 번호 1~10 (img/sp/s{n}.png). null = 아직 안 고름. 한 판에 같은 번호 한 번만
    @Column(name = "sp10")
    private Integer sp10;
    @Column(name = "sp20")
    private Integer sp20;
    @Column(name = "sp30")
    private Integer sp30;

    /** order(10·20·30)번째 도장의 스페셜 만두 (없으면 null) */
    public Integer sp(int order) { return order == 10 ? sp10 : order == 20 ? sp20 : order == 30 ? sp30 : null; }
    public void setSp(int order, Integer no) {
        if (order == 10) sp10 = no; else if (order == 20) sp20 = no; else if (order == 30) sp30 = no;
    }

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;             // 시작하기 누른 시각

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
