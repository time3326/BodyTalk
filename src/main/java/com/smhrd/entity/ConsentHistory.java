package com.smhrd.entity;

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
@Table(name = "consent_history",
       indexes = @Index(name = "idx_consent_member", columnList = "member_id, consent_type"))
public class ConsentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "consent_id")
    private Long consentId;                      // 동의 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "consent_type", nullable = false, length = 30)
    private String consentType;                  // 동의 종류

    @Column(name = "is_agreed", nullable = false, columnDefinition = "TINYINT(1)")
    private boolean agreed;                      // 동의 여부

    @Column(name = "agreed_at", nullable = false)
    private LocalDateTime agreedAt;              // 동의 일시

    @Column(name = "withdrawn_at")
    private LocalDateTime withdrawnAt;           // 철회 일시

    @Column(name = "terms_version", nullable = false, length = 20)
    private String termsVersion;                 // 약관 버전
}