package com.smhrd.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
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
@Table(name = "chatbot_log",
       indexes = @Index(name = "idx_chat_member_time", columnList = "member_id, created_at"))
public class ChatbotLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "chat_id")
    private Long chatId;                         // 대화 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;                     // 질문

    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;                       // 답변

    @Column(name = "safety_level", nullable = false, length = 20)
    @ColumnDefault("'NORMAL'")
    private String safetyLevel = "NORMAL";       // NORMAL/CONSULT

    @Column(name = "actions", columnDefinition = "TEXT")
    private String actions;                      // 답변 아래 [예]/[아니요] 확인 항목(JSON 배열: type, value, message, status, result). 없으면 NULL

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;             // 대화 일시
}