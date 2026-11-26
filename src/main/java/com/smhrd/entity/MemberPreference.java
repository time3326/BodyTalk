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
@Table(name = "member_preference",
       indexes = @Index(name = "idx_pref_member", columnList = "member_id, pref_type"))
public class MemberPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pref_id")
    private Long prefId;                         // 선호도 번호

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;                       // 회원

    @Column(name = "pref_type", nullable = false, length = 20)
    private String prefType;                     // 선호도 구분

    @Column(name = "item_name", nullable = false, length = 100)
    private String itemName;                     // 항목명

    @Column(name = "pref_date")
    private LocalDate prefDate;                  // '오늘만 제외'(TODAY_NO_FOOD / TODAY_NO_EXERCISE)일 때만 그 날짜. 그 날에만 적용되고 다음 날부터는 무시. 영구 항목은 NULL
}