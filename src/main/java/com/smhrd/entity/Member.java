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
@Table(name = "member", uniqueConstraints = @UniqueConstraint(name = "uk_member_nickname", columnNames = "nickname"))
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

    @Column(nullable = false, length = 10)
    @ColumnDefault("'USER'")
    private String role = "USER";                // 권한(USER/ADMIN)

    @CreationTimestamp
    @Column(name = "joined_at", nullable = false, updatable = false)
    private LocalDateTime joinedAt;              // 가입일
}