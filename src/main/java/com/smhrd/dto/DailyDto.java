package com.smhrd.dto;

import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 데일리 기록 챌린지 화면(목록 맨 앞 카드 · 데일리 상세)에 쓰는 값.
 * 화면(JSP)은 getter로 읽는다 (@Getter).
 */
@Getter
public class DailyDto {

    // ---- 오늘 ----
    public LocalDate today;
    public boolean checkedToday;     // 오늘 이미 인증함
    public boolean canCheck;         // 오늘 기록이 1건 이상이라 인증 버튼이 열림 (아직 인증 안 했을 때)
    public int todayMeals;           // 오늘 식단 끼니 수
    public String todayMealText = "";// "아침 · 점심"
    public int todayExerciseCount;   // 오늘 운동 기록 건수
    public int todayExerciseMin;     // 오늘 운동 시간(분)
    public boolean todayBody;        // 오늘 체성분 기록 있음

    // ---- 내 기록 ----
    public int streak;               // 지금 연속 인증 일수 (오늘 아직 안 했으면 어제까지 이어진 것)
    public int longest;              // 최장 연속
    public int total;                // 누적 인증 일수
    public int monthCount;           // 이번 달 인증 일수

    // ---- 칸 ----
    public List<Day> week = new ArrayList<>();   // 목록 카드: 최근 7일 (6일 전 ~ 오늘)
    public List<Day> month = new ArrayList<>();  // 상세 달력: 이번 달 (앞쪽 빈칸은 date=null)
    public List<Badge> badges = new ArrayList<>();

    // ---- 받은 인증 카드 (가장 최근 연속 기간 1장) ----
    public LocalDate runStart;       // 없으면 null
    public LocalDate runEnd;
    public int runDays;
    public boolean runActive;        // 지금도 이어지는 중

    /** 오늘 기록 요약 (목록 카드 아래 작은 글씨) */
    public String getTodaySummary() {
        List<String> s = new ArrayList<>();
        if (todayMeals > 0) s.add("식단 " + todayMeals + "끼");
        if (todayExerciseCount > 0) s.add("운동 " + (todayExerciseMin > 0 ? todayExerciseMin + "분" : todayExerciseCount + "건"));
        if (todayBody) s.add("체성분");
        return s.isEmpty() ? "오늘 기록이 아직 없어요" : "오늘 " + String.join(" · ", s) + " 기록됨";
    }

    /** 다음 배지까지 남은 일수 문구용: 아직 못 받은 첫 배지 */
    public Badge getNextBadge() {
        return badges.stream().filter(b -> !b.got).findFirst().orElse(null);
    }

    @Getter
    public static class Day {
        public LocalDate date;       // 빈칸이면 null
        public boolean checked;
        public boolean today;
        public boolean future;

        public Day(LocalDate date, boolean checked, boolean today, boolean future) {
            this.date = date; this.checked = checked; this.today = today; this.future = future;
        }

        /** 달력 칸 css: y(인증) / now(오늘) / f(앞으로) / e(빈칸) */
        public String getCss() {
            if (date == null) return "e";
            if (checked) return today ? "y now" : "y";
            if (today) return "now";
            return future ? "f" : "";
        }
    }

    @Getter
    public static class Badge {
        public int days;             // 3 / 7 / 14 / 30
        public boolean got;          // 최장 연속이 이만큼 되면 받음
        public int remain;           // 못 받았으면 지금 연속에서 남은 일수

        public Badge(int days, boolean got, int remain) { this.days = days; this.got = got; this.remain = remain; }
    }
}
