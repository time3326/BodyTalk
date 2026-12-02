package com.smhrd.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "member")   // 닉네임 중복 허용 (11/16 팀 결정, uk_member_nickname 제거)
public class Member {

    @Id
    @Column(name = "member_id", length = 50)
    private String memberId;                     // 회원 ID

    @Column(nullable = false, length = 30)
    private String nickname;                     // 닉네임

    @Column(nullable = false, length = 100)
    private String password;                     // 비밀번호

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;                 // 생년월일

    @Column(nullable = false, length = 10)
    private String gender;                       // 성별

    @Column(nullable = false, precision = 5, scale = 1)
    private BigDecimal height;                   // 키

    @Column(name = "medication_type", nullable = false, length = 20)
    @ColumnDefault("'NONE'")
    private String medicationType = "NONE";      // 복용약 종류(NONE/DIET_DRUG/OTHER)

    @Column(name = "medication_status", length = 10)
    private String medicationStatus;             // 다이어트약 상태(USING/STOPPED), DIET_DRUG일 때만 사용, 그 외 null

    @Column(name = "avatar_no")
    private Integer avatarNo;                    // 12/2 내 만두(광택 만두 1~20번, static/img/mandu/m{n}.png). NULL이면 5번(하늘색)

    @Column(nullable = false, length = 10)
    @ColumnDefault("'USER'")
    private String role = "USER";                // 권한(USER/ADMIN)

    @CreationTimestamp
    @Column(name = "joined_at", nullable = false, updatable = false)
    private LocalDateTime joinedAt;              // 가입일

    // 저장 전 검증: DB의 CHECK 제약(chk_member_medication)과 같은 규칙
    @PrePersist
    @PreUpdate
    private void validateMedication() {
        if ("DIET_DRUG".equals(medicationType)) {
            if (!"USING".equals(medicationStatus) && !"STOPPED".equals(medicationStatus)) {
                throw new IllegalStateException("다이어트약 선택 시 복용중/중단을 선택해야 합니다.");
            }
        } else {
            medicationStatus = null;             // 다이어트약이 아니면 상태 값을 비움
        }
    }
}