package com.smhrd.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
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
@Table(name = "customer_inquiry",
       indexes = {
           @Index(name = "idx_inquiry_member_date", columnList = "member_id, created_at"),
           @Index(name = "idx_inquiry_status_date", columnList = "status, created_at")
       })
public class CustomerInquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inquiry_id")
    private Long inquiryId;                      // 문의 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 작성 회원

    @Column(nullable = false, length = 20)
    private String category;                     // 문의 분류

    @Column(nullable = false, length = 200)
    private String title;                        // 제목

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;                      // 문의 내용

    @Column(nullable = false, length = 20)
    @ColumnDefault("'WAITING'")
    private String status = "WAITING";           // WAITING/ANSWERED

    @Column(columnDefinition = "TEXT")
    private String answer;                       // 답변 내용

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answered_by")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Member answeredBy;                   // 답변 관리자 (삭제되면 NULL)

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;            // 답변 일시

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;             // 작성일

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;             // 수정일
}