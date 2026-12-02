package com.smhrd.dto;

import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 12/2 데일리 도장판 화면(챌린지 목록 카드 · 도장판 · 내 정보 · 홈)에 쓰는 값.
 *  - 내가 고른 시작일부터 30일이 한 판. 진행 중에는 시작일을 못 바꾼다
 *  - 그날 식단을 1끼라도 기록하면 출석 도장 1개 (그날 지나서 넣은 기록은 안 셈). 끊김 없음
 *  - 도장에는 그날 고른 내 만두(daily_check.avatar_no)가 찍힌다
 *  - 한 판에 도장 10개 → 10D, 20개 → 20D, 30개 → 30D 배지
 * 화면(JSP)은 getter로 읽는다 (@Getter).
 */
@Getter
public class StampDto {

    public static final int DAYS = 30;
    public static final int MAX_AHEAD = 14;      // 시작일은 오늘부터 14일 뒤까지 고를 수 있음

    /** NONE(한 번도 시작 안 함) / WAIT(시작일 전) / RUN(진행 중) / DONE(지난 판 끝, 새 판 없음) */
    public String state = "NONE";
    public LocalDate today;
    public int avatar = 5;                       // 지금 내 만두 번호 (오늘 도장에 찍힘)

    // ---- 이번 판 (WAIT · RUN) ----
    public LocalDate start, end;
    public int dayNo;                            // n일째 (WAIT면 0)
    public int left;                             // 남은 날 (오늘 빼고)
    public int waitDays;                         // 시작까지 남은 날 (WAIT)
    public int count;                            // 도장 수
    public boolean todayStamp;                   // 오늘 도장 찍힘
    public String todayMeals = "";               // "아침 · 점심"
    public List<Cell> cells = new ArrayList<>(); // 30칸
    public List<Cell> week = new ArrayList<>();  // 목록 카드: 최근 7일

    // ---- 지난 판 (DONE · NONE이 아니면 가장 최근 끝난 판) ----
    public LocalDate lastStart, lastEnd;
    public int lastCount;

    // ---- 배지 (모든 판 합계) ----
    public int total10, total20, total30;

    // ---- 시작일 고르기 ----
    public LocalDate minStart, maxStart;

    public boolean isRunning() { return "RUN".equals(state); }
    public boolean isWaiting() { return "WAIT".equals(state); }
    /** 시작일 고르기 화면을 보여 줄 때 (처음 · 지난 판 끝) */
    public boolean isPick() { return "NONE".equals(state) || "DONE".equals(state); }
    public boolean isB10() { return count >= 10; }
    public boolean isB20() { return count >= 20; }
    public boolean isB30() { return count >= 30; }
    /** 남은 날을 다 채우면 받을 수 있는 최대 도장 수 */
    public int getMaxCount() { return count + left + (isRunning() && !todayStamp ? 1 : 0); }
    public double getPct() { return Math.min(100, count * 100.0 / DAYS); }
    public int getTotalBadges() { return total10 + total20 + total30; }
    public LocalDate getTomorrow() { return today.plusDays(1); }
    /** 다음 주 월요일 */
    public LocalDate getNextMonday() {
        int dow = today.getDayOfWeek().getValue();   // 월 1 ~ 일 7
        return today.plusDays(8 - dow);
    }

    /** 다음 배지까지 남은 도장 수 글자 */
    public String getNextBadge() {
        if (count >= 30) return "30D 배지까지 모두 받았어요";
        int goal = count >= 20 ? 30 : count >= 10 ? 20 : 10;
        return goal + "D 배지까지 " + (goal - count) + "개";
    }

    /** 배지 하나 상태: 받음 / n개 남음 / 이번 판은 여기까지 */
    public String badgeText(int need) {
        if (count >= need) return "받음";
        return getMaxCount() >= need ? (need - count) + "개 남음" : "이번 판은 여기까지";
    }
    public String getB10Text() { return badgeText(10); }
    public String getB20Text() { return badgeText(20); }
    public String getB30Text() { return badgeText(30); }

    @Getter
    public static class Cell {
        public int no;                           // 1 ~ 30일째
        public LocalDate date;
        public Integer avatar;                   // 도장 만두 번호 (도장 없으면 null)
        public int order;                        // 몇 번째 도장 (도장 없으면 0)
        public boolean today;
        public boolean future;

        public Cell(int no, LocalDate date) { this.no = no; this.date = date; }
        public boolean isOn() { return avatar != null; }
        /** 10·20·30번째 도장은 초록 숫자 */
        public boolean isMilestone() { return order > 0 && order % 10 == 0; }
    }
}
