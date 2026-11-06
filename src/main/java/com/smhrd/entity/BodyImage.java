package com.smhrd.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회원당 1장만 저장(덮어쓰기). 이전 파일 삭제는 서비스에서 처리 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "body_image")
public class BodyImage {

    @Id
    @Column(name = "member_id", length = 50)
    private String memberId;                     // 회원 ID (PK)

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "member_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "body_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private BodyComposition bodyComposition;     // 체성분 (삭제되면 NULL)

    @Column(name = "stored_filename", nullable = false, length = 100)
    private String storedFilename;               // 저장 파일명

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;             // 원본 파일명

    @Column(name = "file_type", nullable = false, length = 20)
    private String fileType;                     // 파일 형식

    @Column(name = "file_size", nullable = false)
    private Long fileSize;                       // 파일 용량

    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;                  // 저장 위치

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;            // 업로드 일시
}