package com.smhrd.dto;

import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 챌린지 화면(목록·상세)에 쓰는 값. 엔티티 Challenge + 내 참여 상태 + 계산한 인증 결과.
 * 화면(JSP)은 getter로 읽는다 (@Getter).
 */
@Getter
public class ChallengeDto {
    // ---- challenge 테이블 ----
    public Long id;
    public String title;
    public String description;
    public String verifyType;        // DIET / EXERCISE / BODY
    public String ruleType;          // TOTAL_DAYS / WEEKLY
    public int requiredCount;        // TOTAL_DAYS: 일수, WEEKLY: 주당 횟수
    public LocalDate recruitStartDate; // 모집 시작일 (없으면 null)
    public LocalDate startDate;
    public LocalDate endDate;

    // ---- 계산 값 ----
    public int totalDays;            // 기간 일수 (시작~종료 포함)
    public int totalWeeks;           // 기간 주 수 (7일 단위, 올림)
    public String phase;             // BEFORE(모집 전, 목록에 안 보임) / RECRUIT(모집중) / RUNNING(진행중) / ENDED(종료)
    public Integer dailyMin;         // 12/1 하루 인증 조건 (NULL = 기록 1개)
    public boolean hidden;           // 12/1 관리자가 숨김
    public long participants;        // 참여 인원 (그만둔 사람 제외)

    // ---- 내 참여 ----
    public LocalDate joinedAt;       // 11/26 관리자 회원 관리: 참여일
    public String myStatus;          // null(참여 안 함) / JOINED / ACHIEVED / FAILED / QUIT
    public int verifiedDays;         // 인증된 날 수
    public int weeksMet;             // WEEKLY: 기준을 채운 주 수
    public int thisWeekCount;        // WEEKLY: 이번 주 인증 수
    public boolean todayDone;        // 오늘 인증됐는지

    // ---- 상세 화면 전용 ----
    public List<DayDto> days = new ArrayList<>();          // 날짜 칸
    public List<DayDto> recent = new ArrayList<>();        // 최근 자동 인증 (최근 4일)
    public int todayVerifiedPeople;                        // 오늘 인증한 사람 수
    public String avgVerifiedDays;                         // 평균 인증 일수 ("6.4")
    public List<CommentDto> comments = new ArrayList<>();  // 한마디
    public long commentCount;

    /** 날짜 칸 하나 */
    @Getter
    public static class DayDto {
        public LocalDate date;
        public boolean verified;
        public boolean today;
        public boolean future;
        public DayDto(LocalDate date, boolean verified, boolean today, boolean future) {
            this.date = date; this.verified = verified; this.today = today; this.future = future;
        }
        /** CSS 클래스: y(인증) / miss(기록 없음) / future(아직) + now(오늘) */
        public String getCss() {
            String c = verified ? "y" : future ? "future" : today ? "" : "miss";
            return today ? (c + " now").trim() : c;
        }
    }

    /** 한마디 하나 */
    @Getter
    public static class CommentDto {
        public String nickname;
        public int avatar = 0;       // 12/2 작성자 만두 번호 (static/img/mandu/m{n}.png, 안 고르면 0 = 흰 만두 m0.png)
        public String content;
        public String ago;           // "10분 전"
        public int dayCount;         // 작성자의 인증 일수 ("7일째")
        public boolean mine;
    }

    // ---- 화면 글자 ----
    public boolean isJoined() { return "JOINED".equals(myStatus); }
    /** 참여(신청)한 상태인지: 참여 중·달성·미달성 (그만둔 건 아님) */
    public boolean isMine() { return myStatus != null && !"QUIT".equals(myStatus); }
    public boolean isRecruit() { return "RECRUIT".equals(phase); }
    /** 참여하기 버튼을 보여 줄지: 모집중 + 아직 신청 안 함 */
    public boolean isCanJoin() { return isRecruit() && !isMine(); }

    /** 모집 마감일 = 시작 전날 */
    public LocalDate getRecruitEndDate() { return startDate == null ? null : startDate.minusDays(1); }
    public boolean isWeekly() { return "WEEKLY".equals(ruleType); }

    public String getVerifyLabel() {
        return switch (verifyType == null ? "" : verifyType) {
            case "DIET" -> "식단";
            case "EXERCISE" -> "운동";
            case "BODY" -> "체성분";
            default -> "기록";
        };
    }

    /** 기록하러 가는 주소 (컨텍스트 경로 뒤) */
    public String getRecordPath() {
        return switch (verifyType == null ? "" : verifyType) {
            case "EXERCISE" -> "/record/exercise";
            case "BODY" -> "/record/body";
            default -> "/record/meal";
        };
    }

    /** CSS: 인증 종류 표시 색 */
    public String getSrcCss() {
        return "EXERCISE".equals(verifyType) ? "bl" : "BODY".equals(verifyType) ? "am" : "";
    }

    /** 달성 기준 글자: "12일 이상 기록" / "4주 × 주 3회" */
    /** 12/1 하루 인증 조건 글자: "식단 2끼 이상" / "운동 20분 이상" / "체성분 측정 1번" */
    public String getDailyText() {
        int m = dailyMin == null ? 0 : dailyMin;
        return switch (verifyType == null ? "" : verifyType) {
            case "DIET" -> m >= 3 ? "아침·점심·저녁 3끼 모두" : m == 2 ? "식단 2끼 이상" : "식단 1끼 이상";
            case "EXERCISE" -> m > 0 ? "운동 " + m + "분 이상" : "운동 1개 이상";
            case "BODY" -> "체성분 측정 1번";
            default -> "";
        };
    }

    public String getRuleText() {
        return isWeekly() ? totalWeeks + "주 × 주 " + requiredCount + "회" : requiredCount + "일 이상 기록";
    }

    /** 진행 막대: 지금 값 / 목표 / 최대 */
    public int getProgressNow() { return isWeekly() ? weeksMet : verifiedDays; }
    public int getProgressGoal() { return isWeekly() ? totalWeeks : requiredCount; }
    public int getProgressMax() { return isWeekly() ? totalWeeks : totalDays; }
    public String getProgressUnit() { return isWeekly() ? "주 채움" : "일 인증"; }
    public int getProgressPct() { return getProgressMax() == 0 ? 0 : Math.min(100, getProgressNow() * 100 / getProgressMax()); }
    public String getGoalPct() { return getProgressMax() == 0 ? "0" : String.format("%.1f", getProgressGoal() * 100.0 / getProgressMax()); }

    /** 달성까지 남은 것: "5일" (TOTAL_DAYS만) */
    /** 11/18 홈: WEEKLY 이번 주(시작일부터 7일 단위)에 남은 일수, 오늘 포함 */
    public long getWeekDaysLeft() {
        if (startDate == null) return 0;
        long d = java.time.LocalDate.now().toEpochDay() - startDate.toEpochDay();
        long left = 7 - d % 7;
        if (endDate != null) left = Math.min(left, endDate.toEpochDay() - java.time.LocalDate.now().toEpochDay() + 1);
        return Math.max(0, left);
    }
    /** 11/18 상세 배너: 끝나는 날까지 남은 날 (오늘 포함) */
    public long getDaysLeft() {
        return endDate == null ? 0 : Math.max(0, endDate.toEpochDay() - java.time.LocalDate.now().toEpochDay() + 1);
    }
    /** 11/18 홈: WEEKLY 이번 주에 더 필요한 횟수 */
    public int getWeekNeed() { return Math.max(0, requiredCount - thisWeekCount); }

    public int getRemainDays() { return Math.max(0, requiredCount - verifiedDays); }

    /** 상태 배지: "모집중 · 마감 D-3" / "모집중 · 시작 D-4"(신청함) / "진행중 · D-3" / "종료 · 달성" */
    public String getBadge() {
        LocalDate today = LocalDate.now();
        if ("BEFORE".equals(phase)) return "모집 전";
        if (isRecruit()) {
            if (isMine()) return "모집중 · 시작 D-" + (startDate.toEpochDay() - today.toEpochDay());
            long d = getRecruitEndDate().toEpochDay() - today.toEpochDay();
            return "모집중 · " + (d == 0 ? "오늘 마감" : "마감 D-" + d);
        }
        if ("RUNNING".equals(phase)) return "진행중 · D-" + (endDate.toEpochDay() - today.toEpochDay());
        if ("ACHIEVED".equals(myStatus)) return "종료 · 달성";
        if ("FAILED".equals(myStatus)) return "종료 · 미달성";
        return "종료";
    }

    /** 배지 색: 모집중 파랑(recruit) / 진행중·달성 초록(done) / 그 밖 회색 */
    public String getBadgeCss() {
        if (isRecruit()) return "recruit";
        if ("RUNNING".equals(phase) || "ACHIEVED".equals(myStatus)) return "done";
        return "";
    }

    /** 짧은 상태 글자 (목록 카드 아래): 모집중 / 진행중 / 종료 */
    public String getPhaseLabel() {
        return switch (phase == null ? "" : phase) {
            case "RECRUIT" -> "모집중";
            case "RUNNING" -> "진행중";
            case "BEFORE" -> "모집 전";
            default -> "종료";
        };
    }

    /** 모집 마감까지 남은 날 (모집중일 때) */
    public long getRecruitDaysLeft() {
        return startDate == null ? 0 : Math.max(0, getRecruitEndDate().toEpochDay() - LocalDate.now().toEpochDay());
    }

    /** 기간 3칸 CSS: 모집/진행/종료 칸이 지난 칸(done)인지 지금 칸(now)인지 */
    public String getRecruitCss() { return isRecruit() ? "now" : "BEFORE".equals(phase) ? "" : "done"; }
    public String getRunCss() { return "RUNNING".equals(phase) ? "now" : "ENDED".equals(phase) ? "done" : ""; }
    public String getEndCss() { return "ENDED".equals(phase) ? "now" : ""; }
}
