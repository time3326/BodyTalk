package com.smhrd.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 11/26 관리자 회원 관리 화면 값 (멘토 피드백: 관리자 계정은 회원 화면과 따로).
 * Row = 회원 한 줄, Join = [참여 챌린지]를 펼쳤을 때 챌린지 한 줄.
 */
public class AdminMemberDto {

    /** 회원 목록 한 줄 */
    public static class Row {
        public String memberId;
        public String nickname;
        public LocalDate joinedAt;       // 가입일
        public String goalType;          // 진행 중 목표 (없으면 null)
        public LocalDate lastRecord;     // 식단·운동·체성분 중 가장 최근 기록 날짜 (없으면 null)
        public int challengeCount;       // 참여한 챌린지 수 (그만둔 것 포함) + 데일리 기록 시작했으면 1

        public String getMemberId() { return memberId; }
        public String getNickname() { return nickname; }
        public LocalDate getJoinedAt() { return joinedAt; }
        public String getGoalType() { return goalType; }
        public LocalDate getLastRecord() { return lastRecord; }
        public int getChallengeCount() { return challengeCount; }

        /** 이용 중 / 7일 넘게 기록 없음 / 기록 없음 */
        public String getStatusLabel() {
            if (lastRecord == null) return "기록 없음";
            return ChronoUnit.DAYS.between(lastRecord, LocalDate.now()) > 7 ? "7일 넘게 기록 없음" : "이용 중";
        }
        public boolean isWarn() { return !"이용 중".equals(getStatusLabel()); }
    }

    /** 펼친 회원의 참여 챌린지 한 줄 */
    public static class Join {
        public String title;
        public String kind;              // 식단 / 운동 / 체성분 / 데일리
        public String kindCss;           // diet / exercise / body / daily
        public LocalDate start;
        public LocalDate end;
        public String periodNote = "";   // 데일리: "(2번째 판)"
        public LocalDate joinedAt;       // 참여일 (데일리는 첫 인증일)
        public String progressText;      // "3 / 10일 인증", "2 / 4주 채움", "5일째 · 인증 4일"
        public int pct;                  // 막대 0~100
        public String status;            // 시작 전 / 진행 중 / 달성 / 실패 / 그만둠

        public String getTitle() { return title; }
        public String getKind() { return kind; }
        public String getKindCss() { return kindCss; }
        public LocalDate getStart() { return start; }
        public LocalDate getEnd() { return end; }
        public String getPeriodNote() { return periodNote; }
        public LocalDate getJoinedAt() { return joinedAt; }
        public String getProgressText() { return progressText; }
        public int getPct() { return pct; }
        public String getStatus() { return status; }
        public String getStatusCss() {
            return switch (status) {
                case "달성" -> "done";
                case "진행 중" -> "run";
                case "시작 전" -> "before";
                default -> "off";
            };
        }
    }
}
