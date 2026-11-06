package com.smhrd.entity;

import java.time.LocalDateTime;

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
@Table(name = "member_memory",
       uniqueConstraints = @UniqueConstraint(name = "uk_memory_member_key", columnNames = {"member_id", "memory_key"}))
public class MemberMemory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "memory_id")
    private Long memoryId;                       // 기억 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "memory_key", nullable = false, length = 30)
    private String memoryKey;                    // 기억 항목

    @Column(name = "memory_value", nullable = false, length = 100)
    private String memoryValue;                  // 기억 값

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private ChatbotLog chat;                     // 대화 (삭제되면 NULL)

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;             // 수정일
}