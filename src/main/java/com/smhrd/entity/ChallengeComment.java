package com.smhrd.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// [선택 기능] 챌린지 한마디. 한마디를 빼기로 하면 이 파일은 넣지 않음
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "challenge_comment",
       indexes = @Index(name = "idx_chcomment_challenge_time", columnList = "challenge_id, created_at"))
public class ChallengeComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "comment_id")
    private Long commentId;                      // 한마디 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Challenge challenge;                 // 챌린지

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 작성 회원

    @Column(nullable = false, length = 40)
    private String content;                      // 내용 (40자). 금지어가 있으면 저장 전에 막음 (BannedWords)

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;             // 작성일
}
