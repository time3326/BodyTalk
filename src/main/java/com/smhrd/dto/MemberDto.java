package com.smhrd.dto;

import java.time.LocalDate;

/** 회원 (DB: member, consent_history) */
public class MemberDto {
    public String memberId;
    public String nickname;
    public String gender;            // F / M
    public LocalDate birthDate;
    public Double height;            // cm
    public String role;              // USER / ADMIN
    public LocalDate joinDate;

    public String medicationType;    // NONE / OBESITY / OTHER  (member.medication_type)
    public Integer avatarNo;          // 12/2 내 만두 1~20 (member.avatar_no, 없으면 null)
    public String medicationStatus;  // USING / STOPPED (다이어트약일 때만, member.medication_status)
    public String medicationName;    // member.medication_name (11/06 추가 결정)
    public boolean sensitiveConsent; // 민감정보 동의 여부 (consent_history)
    public LocalDate consentDate;

    public String plan;              // FREE / PAID
    public Integer chatUsedToday;    // 오늘 사용한 AI 코치 질문 수 (chatbot_log 집계)
    public Integer chatLimit;        // 무료 5

    public boolean isAdmin() { return "ADMIN".equals(role); }
    /** 12/2 내 만두 번호 (안 골랐으면 5번 하늘색). 그림: /img/mandu/m{번호}.png */
    public int getAvatar() { return avatarNo == null || avatarNo < 1 || avatarNo > 20 ? 5 : avatarNo; }
    public boolean onMedication() { return medicationType != null && !"NONE".equals(medicationType); }
    public Integer chatRemaining() {
        return (chatLimit == null || chatUsedToday == null) ? null : Math.max(0, chatLimit - chatUsedToday);
    }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getMemberId() { return memberId; }
    public String getNickname() { return nickname; }
    public String getGender() { return gender; }
    public LocalDate getBirthDate() { return birthDate; }
    public Double getHeight() { return height; }
    public String getRole() { return role; }
    public LocalDate getJoinDate() { return joinDate; }
    public String getMedicationType() { return medicationType; }
    public String getMedicationStatus() { return medicationStatus; }
    public String getMedicationName() { return medicationName; }
    public boolean isSensitiveConsent() { return sensitiveConsent; }
    public LocalDate getConsentDate() { return consentDate; }
    public String getPlan() { return plan; }
    public Integer getChatUsedToday() { return chatUsedToday; }
    public Integer getChatLimit() { return chatLimit; }
}
