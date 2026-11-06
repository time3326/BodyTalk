package com.smhrd.entity;

import java.time.LocalDate;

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
@Table(name = "coaching",
       indexes = @Index(name = "idx_coaching_member_date", columnList = "member_id, coaching_date"))
public class Coaching {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "coaching_id")
    private Long coachingId;                     // 코칭 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "coaching_type", nullable = false, length = 20)
    private String coachingType;                 // 코칭 구분

    @Column(name = "coaching_date", nullable = false)
    private LocalDate coachingDate;              // 코칭일

    @Column(nullable = false, columnDefinition = "TEXT")
    private String recommendation;               // 추천 내용

    @Column(columnDefinition = "TEXT")
    private String reason;                       // 추천 근거

    @Column(name = "drug_notice", length = 300)
    private String drugNotice;                   // 복용약 안내
}