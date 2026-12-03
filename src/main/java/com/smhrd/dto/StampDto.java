package com.smhrd.dto;

import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 12/2 데일리 도장판 화면(챌린지 목록 카드 · 도장판 · 내 정보 · 홈)에 쓰는 값.
 *  - 내가 고른 시작일부터 30일이 한 판. 진행 중에는 시작일을 못 바꾼다
 *  - 그날 식단을 1끼라도 기록하면 출석 도장 1개 (그날 지나서 넣은 기록은 안 셈). 끊김 없음
 *  - 도장에는 그날 고른 도장 만두(daily_check.avatar_no)가 찍힌다. 도장 만두는 판마다 따로(daily_round.stamp_avatar), 프로필 만두와 별개
 *  - 10·20·30번째 도장은 스페셜 만두(1~10)를 골라 붙인다. 한 판에 같은 만두 한 번만, 판이 끝나기 전까지 나중에 골라도 됨
 *  - 한 판에 도장 10개 → 10D, 20개 → 20D, 30개 → 30D 배지
 * 화면(JSP)은 getter로 읽는다 (@Getter).
 */
@Getter
public class StampDto {

    public static final int DAYS = 30;
    /** 스페셜 만두 이름 (img/sp/s1~s10.png 순서) */
    public static final String[] SP_NAMES = {"딸기", "오렌지", "레몬", "멜론", "소다", "포도", "체리", "진주", "민트", "라벤더"};
    public static String spName(int no) { return no >= 1 && no <= SP_NAMES.length ? SP_NAMES[no - 1] : ""; }

    /** NONE(한 번도 시작 안 함) / WAIT(시작일 전) / RUN(진행 중) / DONE(지난 판 끝, 새 판 없음) */
    public String state = "NONE";
    public LocalDate today;
    public int avatar = 5;                       // 도장 만두 번호 (오늘 도장에 찍힘). 이 판에서 고른 게 없으면 프로필 만두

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
    public int sp10, sp20, sp30;                 // 붙인 스페셜 만두 번호 (0 = 아직)
    public int spWait;                           // 스페셜 만두를 고를 차례인 도장 번호 (10·20·30, 없으면 0)

    // ---- 지난 판 (DONE · NONE이 아니면 가장 최근 끝난 판) ----
    public LocalDate lastStart, lastEnd;
    public int lastCount;

    // ---- 배지 (모든 판 합계) ----
    public int total10, total20, total30;
    public List<Badge> badges = new ArrayList<>(); // 12/3 내 정보: 받은 데일리 뱃지 한 장씩, 최근에 받은 순

    // ---- 시작일 고르기 (12/2 끝 제한 없음: 오늘 이후 아무 날) ----
    public LocalDate minStart;

    public boolean isRunning() { return "RUN".equals(state); }
    public boolean isWaiting() { return "WAIT".equals(state); }
    /** 시작일 고르기 화면을 보여 줄 때 (처음 · 지난 판 끝) */
    public boolean isPick() { return "NONE".equals(state) || "DONE".equals(state); }
    public boolean isB10() { return count >= 10; }
    public boolean isB20() { return count >= 20; }
    public boolean isB30() { return count >= 30; }
    public int spOf(int order) { return order == 10 ? sp10 : order == 20 ? sp20 : order == 30 ? sp30 : 0; }
    public String getSp10Name() { return spName(sp10); }
    public String getSp20Name() { return spName(sp20); }
    public String getSp30Name() { return spName(sp30); }
    /** 이번 판에 이미 붙인 스페셜 만두 번호인지 (고르기 창에서 흐리게) */
    public boolean spUsed(int no) { return no > 0 && (sp10 == no || sp20 == no || sp30 == no); }
    public List<Integer> getSpUsed() {
        List<Integer> u = new ArrayList<>();
        for (int k : new int[] {sp10, sp20, sp30}) if (k > 0) u.add(k);
        return u;
    }
    /** 오늘 도장이 스페셜이면 그 번호 (아니면 0) */
    public int getTodaySp() { return todayStamp && count % 10 == 0 ? spOf(count) : 0; }
    public String getTodaySpName() { return spName(getTodaySp()); }
    /** 30칸 다 채우고 30번째 스페셜까지 붙임 */
    public boolean isFull() { return count >= DAYS && sp30 > 0; }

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
        if (count >= need) return spOf(need) > 0 ? spName(spOf(need)) + " 만두 붙임" : "받음 · 스페셜 만두 고르기 전";
        return getMaxCount() >= need ? (need - count) + "개 남음" : "이번 판은 여기까지";
    }
    public String getB10Text() { return badgeText(10); }
    public String getB20Text() { return badgeText(20); }
    public String getB30Text() { return badgeText(30); }

    /** 12/3 데일리 뱃지 한 장: need(10·20·30)번째 도장을 채운 판의 시작일 ~ 그 도장을 찍은 날 */
    @Getter
    public static class Badge {
        public int need;
        public LocalDate from, to;
        public Badge(int need, LocalDate from, LocalDate to) { this.need = need; this.from = from; this.to = to; }
    }

    @Getter
    public static class Cell {
        public int no;                           // 1 ~ 30일째
        public LocalDate date;
        public Integer avatar;                   // 도장 만두 번호 (도장 없으면 null)
        public int order;                        // 몇 번째 도장 (도장 없으면 0)
        public boolean today;
        public boolean future;
        public int special;                      // 붙인 스페셜 만두 번호 (10·20·30번째 도장만, 0 = 아직)
        public String spName = "";

        public Cell(int no, LocalDate date) { this.no = no; this.date = date; }
        public boolean isOn() { return avatar != null; }
        /** 10·20·30번째 도장은 초록 숫자 */
        public boolean isMilestone() { return order > 0 && order % 10 == 0; }
        /** 10·20·30번째 도장인데 스페셜 만두를 아직 안 고름 → 금빛 '?' 칸 */
        public boolean isSpWait() { return isMilestone() && special == 0; }
    }
}
