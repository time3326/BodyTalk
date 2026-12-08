package com.smhrd.dto;

import lombok.Getter;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 데일리 기록 챌린지 화면(목록 맨 앞 카드 · 데일리 상세)에 쓰는 값. (11/13 새 규칙)
 *  - 하루 판정: 초록(내 칼로리 범위 안) / 주황(기록했지만 초과·너무 적음) / 하양(기록 없음)
 *  - 30일 한 판: 처음 인증한 날부터 30일씩
 *  - 연속 구간: 하양이면 끊김. 주황은 끊지 않고 일수에도 안 더함. 한 구간에 주황 3번째면 끊김
 *  - 배지: 구간마다 14일마다 14일 배지 + 남은 7일 이상이면 7일 배지. 한 판 30일 모두 초록이면 스페셜 만두
 * 화면(JSP)은 getter로 읽는다 (@Getter).
 */
@Getter
public class DailyDto {

    /** 한 연속 구간에서 허용하는 주황 수. 이걸 넘는 주황(3번째)이 오면 구간이 끊긴다 */
    public static final int ORANGE_LIMIT = 2;
    public static final int ROUND_DAYS = 30;

    // ---- 오늘 기록 ----
    public LocalDate today;
    public boolean checkedToday;     // 오늘 버튼을 이미 누름
    public boolean canCheck;         // 오늘 기록이 1건 이상이라 버튼이 열림 (아직 안 눌렀을 때)
    public int todayMeals;           // 오늘 식단 끼니 수 (아침·점심·저녁·간식 종류 수)
    public String todayMealText = "";// "아침 · 점심"
    public int todayExerciseCount;   // 오늘 운동 기록 건수
    public int todayExerciseMin;     // 오늘 운동 시간(분)
    public boolean todayBody;        // 오늘 체성분 기록 있음
    public int todayKcal;            // 오늘 식단 칼로리 합

    // ---- 오늘 판정 ----
    public String todayTone = "";    // g(초록) / o(주황) / ""(기록 없음)
    public String todayReason = "NONE"; // OK / NO_RANGE / OVER / LOW / NO_MEAL / NO_EXERCISE / NONE

    // ---- 내 칼로리 범위 ----
    public Integer kcalTarget;       // 목표 칼로리. 체성분(기초대사량)이 없으면 null → 칼로리는 안 봄
    public Integer kcalLow;          // 이보다 적으면 주황: 감량·탄탄한 몸은 기초대사량 이상, 그 밖은 목표의 70%
    public Integer kcalHigh;         // 감량 100%, 유지·근육 110%
    public boolean exerciseOnly;     // 코칭 범위 '운동만' → 식단 1끼 + 운동 1건, 칼로리 안 봄
    public int mealPlan;             // 가입 때 고른 하루 끼니 수 (0 = 안 고름, 4 = 3끼+야식)

    // ---- 30일 한 판 ----
    public boolean started;          // 한 번이라도 인증함 (첫 인증일 = 첫 판 시작일)
    public LocalDate roundStart;
    public LocalDate roundEnd;
    public int roundNo;              // 몇 번째 판
    public int roundDay;             // 오늘이 이번 판 며칠째
    public List<Cell> cells = new ArrayList<>(); // 이번 판 30칸
    public int green, orange, white; // 이번 판 (오늘 아직 안 누른 건 빼고)

    // ---- 지금 연속 구간 ----
    public int streak;               // 지금 구간의 초록 일수
    public int runOrange;            // 지금 구간의 주황 수
    public LocalDate runStart;       // 지금 구간 시작일 (없으면 null)

    // ---- 배지 (모든 판 합계) ----
    public int badge7, badge14, special;
    public int roundBadge7, roundBadge14, roundSpecial;   // 11/24 이번 판에서 받은 것만 (데일리 화면 '내 배지'용, 내 정보는 누적)
    public boolean specialPossible;  // 이번 판에 아직 주황·하양이 없음
    public LocalDate specialStart, specialEnd;   // 가장 최근 스페셜 만두를 받은 판 (없으면 null)

    // ---- 11/23 모은 인증 카드 (내 정보 카드 모음집): 한 구간이 7·14·30일째가 된 날마다 1장, 최근 것이 앞 ----
    public List<CardGot> cardsGot = new ArrayList<>();

    // ---- 목록 카드: 최근 7일 ----
    public List<Day> week = new ArrayList<>();

    // ================= 화면 문구 =================

    /** 오늘 기록 요약 (목록 카드 아래 작은 글씨) */
    public String getTodaySummary() {
        List<String> s = new ArrayList<>();
        if (todayMeals > 0) s.add("식단 " + todayMeals + "끼" + (todayKcal > 0 ? " " + fmt(todayKcal) + "kcal" : ""));
        if (todayExerciseCount > 0) s.add("운동 " + (todayExerciseMin > 0 ? todayExerciseMin + "분" : todayExerciseCount + "건"));
        if (todayBody) s.add("체성분");
        return s.isEmpty() ? "오늘 기록이 아직 없어요" : "오늘 " + String.join(" · ", s);
    }

    /** 평소 끼니보다 적게 기록한 날 (끼니 수는 조건이 아니라 안내에만 씀) */
    public boolean isShortMeals() {
        return !exerciseOnly && mealPlan > 0 && todayMeals > 0 && todayMeals < mealPlan;
    }

    public String getMealPlanText() {
        return mealPlan == 4 ? "3끼+야식" : mealPlan + "끼";
    }

    /** 이 날을 주황으로 남기면 지금 구간의 몇 번째 주황인지 */
    private int nextOrange() {
        return checkedToday ? runOrange : runOrange + 1;
    }

    public String getJudgeTitle() {
        switch (todayReason) {
            case "OK": case "NO_RANGE":
                if (isShortMeals()) return "평소 " + getMealPlanText() + " 중 " + todayMeals + "끼 기록했어요";
                return "지금 초록이에요";
            case "OVER": return "목표 칼로리를 넘었어요";
            case "LOW": return "너무 적게 먹었어요";
            case "NO_MEAL": return "식단 기록이 없어요";
            case "NO_EXERCISE": return exerciseOnly && todayMeals == 0 ? "식단 1끼가 더 필요해요" : "운동 1건이 더 필요해요";
            default: return "오늘 기록이 아직 없어요";
        }
    }

    public String getJudgeDesc() {
        String orangeTail = " 이번 연속 구간 주황 " + nextOrange() + "번째예요."
            + (nextOrange() > ORANGE_LIMIT ? " 3번째 주황이라 연속이 끊겨요." : " 3번째 주황이면 연속이 끊겨요.");
        switch (todayReason) {
            case "OK":
                if (exerciseOnly) return "코칭 범위가 '운동만'이라 식단 1끼 + 운동 1건이면 인증이에요. 칼로리는 보지 않아요.";
                if (isShortMeals()) return "오늘 " + todayMeals + "끼만 기록했지만 칼로리가 내 범위 안이라 지금은 초록이에요. 아직 드실 거면 마저 기록해 주세요.";
                return "칼로리가 내 범위 안이에요. 이대로 하루가 끝나면 오늘은 초록으로 확정돼요.";
            case "NO_RANGE":
                return "체성분(기초대사량) 기록이 없어 칼로리는 보지 않아요. 체성분을 기록하면 내 칼로리 범위가 생겨요.";
            case "OVER":
                return "기록은 남아요. 연속은 이어지지만 초록 일수(카드 색)에는 들어가지 않아요." + orangeTail;
            case "LOW":
                return "내 최소 칼로리보다 적어요. 굶는 건 건강한 감량이 아니라서 초록으로 인증하지 않아요." + orangeTail;
            case "NO_MEAL":
                return "운동·체성분만 있는 날은 주황이에요. 식단을 기록하면 칼로리로 판정해요." + orangeTail;
            case "NO_EXERCISE":
                return "코칭 범위가 '운동만'이라 식단 1끼 + 운동 1건이 있어야 초록이에요." + orangeTail;
            default:
                return "식단을 기록하면 내 칼로리 범위로 판정해요. 기록이 하나도 없는 날은 하얀 칸이 되고 연속이 끊겨요.";
        }
    }

    public String getJudgeFoot() {
        if (checkedToday) return "따로 누를 버튼은 없어요. 기록할 때마다 다시 판정하고, 밤 12시에 오늘 칸이 확정돼요.";
        switch (todayReason) {
            case "OK": case "NO_RANGE":
                return isShortMeals() ? "끼니 수는 인증 조건이 아니에요. 대충 1끼만 적으면 최소 칼로리에 못 미쳐 주황이 돼요."
                                      : "초록 칸이 되고, 초록 일수가 1일 늘어요.";
            case "OVER": return "치킨·피자·맥주를 먹은 날도 기록하면 연속이 끊기지 않아요. (한 구간에 주황 2번까지)";
            case "LOW": return "약을 쓰는 중이라 입맛이 없다면 AI 코치에게 단백질 위주 식단을 물어보세요.";
            case "NONE": return "";
            default: return "기록하면 버튼 없이 자동으로 판정돼요.";
        }
    }

    /** 칼로리 줄자의 끝값 */
    public int getGaugeMax() {
        int hi = kcalHigh == null ? 2000 : kcalHigh;
        return Math.max((int) (hi * 1.6), (int) (todayKcal * 1.08));
    }
    public String getGaugeLowPct()  { return pct(kcalLow == null ? 0 : kcalLow); }
    public String getGaugeWidthPct(){ return pct(kcalHigh == null || kcalLow == null ? 0 : kcalHigh - kcalLow); }
    public String getGaugeHighPct() { return pct(kcalHigh == null ? 0 : kcalHigh); }
    public String getGaugePinPct()  { return pct(Math.min(todayKcal, getGaugeMax())); }
    private String pct(int v) { return String.format("%.1f", v * 100.0 / getGaugeMax()); }

    /** 범위 밖으로 벗어난 양: "+750 kcal" / "-300 kcal" */
    public String getKcalGap() {
        if (kcalLow == null) return "";
        if (todayKcal > kcalHigh) return "+" + fmt(todayKcal - kcalHigh) + " kcal";
        if (todayKcal < kcalLow) return "-" + fmt(kcalLow - todayKcal) + " kcal";
        return "";
    }

    // ---- 연속 구간 막대 · 카드 ----

    /** 막대에 보이는 일수: 14일을 넘으면 다음 14일 칸으로 (15일 → 1) */
    public int getBarDays() { return streak == 0 ? 0 : (streak - 1) % 14 + 1; }
    public String getBarPct() { return String.format("%.1f", getBarDays() * 100.0 / 14); }

    /** 11/18 카드 색: 1~13일 초록(t7), 14~29일 파랑(t21), 30일 분홍(t30) */
    public String getCardCss() { return streak >= 30 ? "t30" : streak >= 14 ? "t21" : "t7"; }

    /** 11/18 카드 아래 막대: 다음 색 카드까지 진행률 (초록 0→14일, 파랑 14→30일, 분홍은 가득) */
    public String getCardPct() {
        double p = streak >= 30 ? 100 : streak >= 14 ? (streak - 14) * 100.0 / 16 : streak * 100.0 / 14;
        return String.format("%.1f", p);
    }

    /** 11/18 카드 아래 한 줄 */
    public String getCardGoal() {
        if (streak >= 30) return "30일 연속 기록 달성! 가장 높은 분홍 카드예요";
        if (streak >= 14) return "30일 분홍 카드까지 " + (30 - streak) + "일";
        return "14일 파란 카드까지 " + (14 - streak) + "일";
    }

    /** 11/18 달성 안내 배너: 오늘 칸이 초록이면 다음 배지까지 남은 날 */
    public boolean isShowGreenBanner() { return checkedToday && "g".equals(todayTone); }

    public String getCardNext() {
        int left = 14 - getBarDays();
        if (left == 0) return "14일 배지 받음 · 다음 14일 시작";
        return (getBarDays() < 7 ? "7일 초록 배지까지 " + (7 - getBarDays()) + "일 · " : "") + "14일 파랑 배지까지 " + left + "일";
    }

    /** 7일 배지 아래 글: 이번 판에서 받았으면 개수, 아니면 남은 일수 */
    public String getBadge7Text()  { return roundBadge7 > 0 ? roundBadge7 + "개 받음" : (7 - getBarDays() % 7) + "일 남음"; }
    public String getBadge14Text() { return roundBadge14 > 0 ? roundBadge14 + "개 받음" : (14 - getBarDays()) + "일 남음"; }
    public String getSpecialText() {
        if (roundSpecial > 0) return "이번 판 받음";
        if (!started) return "첫 인증부터 30일 모두 초록";
        if (!specialPossible) return "이번 판은 어려워요 · " + roundEnd.plusDays(1).getMonthValue() + "월 " + roundEnd.plusDays(1).getDayOfMonth() + "일 새 판에 도전";
        return (ROUND_DAYS - green) + "일 남음";
    }

    /** 스페셜 축하 띠: 스페셜을 받은 판이 끝난 날부터 7일 동안 */
    public boolean isShowSpecial() {
        return specialEnd != null && !today.isAfter(specialEnd.plusDays(SPECIAL_SHOW_DAYS));
    }
    public static final int SPECIAL_SHOW_DAYS = 7;

    public long getRoundLeft() { return roundEnd == null ? 0 : ChronoUnit.DAYS.between(today, roundEnd); }

    private static String fmt(int n) { return String.format("%,d", n); }

    // ================= 칸 =================

    /** 이번 판 30칸 중 1칸 */
    @Getter
    public static class Cell {
        public int no;               // 1 ~ 30일째
        public LocalDate date;
        public String css;           // g / o / w / now / f
        public boolean broke;        // 3번째 주황이라 여기서 구간이 끊김

        public Cell(int no, LocalDate date, String css, boolean broke) {
            this.no = no; this.date = date; this.css = css; this.broke = broke;
        }

        public String getMark() {
            return css.startsWith("g") ? "✓" : css.startsWith("o") ? "!" : "";
        }
    }

    /** 11/23 모은 인증 카드 1장: days = 7 / 14 / 30, css = t7 / t21 / t30 */
    @Getter
    public static class CardGot {
        public int days;
        public String css;
        public LocalDate from;       // 그 연속 구간 시작일
        public LocalDate to;         // 7·14·30일째가 된 날
        public CardGot(int days, LocalDate from, LocalDate to) {
            this.days = days; this.from = from; this.to = to;
            this.css = days >= 30 ? "t30" : days >= 14 ? "t21" : "t7";
        }
    }

    /** 목록 카드 최근 7일 1칸 */
    @Getter
    public static class Day {
        public LocalDate date;
        public String tone;          // g / o / w / ""(오늘 아직 판정 전 · 판 시작 전)
        public boolean today;

        public Day(LocalDate date, String tone, boolean today) { this.date = date; this.tone = tone; this.today = today; }

        public boolean isChecked() { return "g".equals(tone); }

        /** .wk i 의 css: y(초록) / o(주황) / now(오늘) */
        public String getCss() {
            String c = "g".equals(tone) ? "y" : "o".equals(tone) ? "o" : "";
            return today ? (c + " now").trim() : c;
        }

        public String getMark() { return "g".equals(tone) ? "✓" : "o".equals(tone) ? "!" : ""; }
    }
}
