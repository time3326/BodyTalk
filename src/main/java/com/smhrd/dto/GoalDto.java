package com.smhrd.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 목표 (DB: member_goal) */
public class GoalDto {
    public String goalType;          // 체중 감량 / 탄탄한 몸 (11/19)
    public Double startWeight;
    public Double targetWeight;
    public LocalDate startDate;
    public LocalDate targetDate;
    public String goalStatus;
    public Double currentWeight;     // 최근 body_composition.weight
    public LocalDate expectedDate;   // 현재 속도로 계산한 예상 도달일 (백엔드 계산)
    public Double weeklyPace;        // 최근 주당 변화량 (11/18 PageDataService.pace. 체중 감량 = kg, 탄탄한 몸 = 체지방률 %p)
    public boolean stalled;          // 11/18 목표 쪽으로 안 가고 있음 (예상 도달일 계산 불가)
    public boolean estimated;        // 12/10 탄탄한 몸: 기록이 부족해 내 속도 대신 보통 속도(주 체지방률 0.25%p 감소)로 추정한 expectedDate면 true
    public Double startMuscle;       // member_goal.start_muscle_mass
    public Double currentMuscle;     // 최근 body_composition.skeletal_muscle_mass
    // 11/19 탄탄한 몸: 체지방률(%) 기준. 체지방률 = 체지방량 ÷ 체중 × 100 (body_composition에 체지방률 칸이 없어서 계산)
    public Double startFatRate;      // member_goal.start_body_fat_mass ÷ start_weight
    public Double targetFatRate;     // member_goal.target_body_fat_rate ("아직 모르겠어요"면 첫 체성분 전까지 null)
    public Double currentFatRate;    // 최근 body_composition

    public int totalWeeks() {
        if (startDate == null || targetDate == null) return 0;
        return (int) Math.max(1, Math.round(ChronoUnit.DAYS.between(startDate, targetDate) / 7.0));
    }
    public int currentWeek() {
        if (startDate == null) return 0;
        long w = ChronoUnit.DAYS.between(startDate, LocalDate.now()) / 7 + 1;
        return (int) Math.max(1, Math.min(w, totalWeeks()));
    }
    public Integer progressPercent() {
        if (startWeight == null || targetWeight == null || currentWeight == null) return null;
        double total = startWeight - targetWeight;
        if (total == 0) return 0;
        double p = (startWeight - currentWeight) / total;
        return (int) Math.round(Math.max(0, Math.min(1, p)) * 100);
    }
    public Double remaining() {
        if (currentWeight == null || targetWeight == null) return null;
        return Math.round(Math.abs(currentWeight - targetWeight) * 10) / 10.0;
    }
    /** 11/19 체지방률 진행률 0~100 (탄탄한 몸). 시작·목표·현재 중 하나라도 없으면 null */
    public Integer fatPercent() {
        if (startFatRate == null || targetFatRate == null || currentFatRate == null) return null;
        double total = startFatRate - targetFatRate;
        if (total <= 0) return currentFatRate <= targetFatRate ? 100 : 0;   // 시작부터 목표 이하
        double p = (startFatRate - currentFatRate) / total;
        return (int) Math.round(Math.max(0, Math.min(1, p)) * 100);
    }
    /** 남은 체지방률 %p */
    public Double fatRemaining() {
        if (currentFatRate == null || targetFatRate == null) return null;
        return Math.round(Math.max(0, currentFatRate - targetFatRate) * 10) / 10.0;
    }

    // ---- 11/19 화면 공통 문구 (체중 감량 = kg, 탄탄한 몸 = 체지방률 %) ----
    private static String kg(Double v) { return v == null ? "—" : v + "kg"; }
    private static String pct(Double v) { return v == null ? "—" : (Math.round(v * 10) / 10.0) + "%"; }
    /** 진행률 (목표 종류에 맞춰) */
    public Integer percent() { return muscleGoal() ? fatPercent() : progressPercent(); }
    public String currentText() { return muscleGoal() ? "체지방률 " + pct(currentFatRate) : kg(currentWeight); }
    public String startText() { return muscleGoal() ? pct(startFatRate) : kg(startWeight); }
    public String targetText() { return muscleGoal() ? (targetFatRate == null ? "정하는 중" : pct(targetFatRate)) : kg(targetWeight); }
    public String remainingText() {
        if (muscleGoal()) { Double r = fatRemaining(); return r == null ? "—" : r + "%p"; }
        Double r = remaining(); return r == null ? "—" : r + "kg";
    }
    /** 11/20 홈 목표 진행: 현재 값·목표 값 (단위만, 앞말 없이)과 이름 */
    public String currentValue() { return muscleGoal() ? pct(currentFatRate) : kg(currentWeight); }
    public String currentLabel() { return muscleGoal() ? "현재 체지방률" : "현재 몸무게"; }
    /** 11/20 홈 막대 왼쪽 끝 (시작 값은 member_goal에 고정) */
    public String startLabel() { return muscleGoal() ? "시작 체지방률" : "시작 몸무게"; }
    /** 시작 값 (없는 옛 기록이면 지금 값으로 대신) */
    public String startValue() {
        if (muscleGoal()) return pct(startFatRate != null ? startFatRate : currentFatRate);
        return kg(startWeight != null ? startWeight : currentWeight);
    }
    public String targetLabel() { return muscleGoal() ? "목표 체지방률" : "목표 몸무게"; }
    /** 11/20 홈 비만두 이름표: "다이어트" / "탄탄한 몸" */
    public String charLabel() { return muscleGoal() ? "탄탄한 몸" : "다이어트"; }
    /** 11/20 홈 "내가 선택한 목표 기간": "12주 · 2월 12일까지" / 기간 없는 목표면 null */
    public String pickedPeriod() {
        if (targetDate == null) return null;
        return totalWeeks() + "주 · " + targetDate.getMonthValue() + "월 " + targetDate.getDayOfMonth() + "일까지";
    }
    /** 11/20 예상일과 고른 기간 비교 한 줄 ("고른 기간 안에 도착해요" / "고른 기간보다 2주 늦어요"). 비교할 수 없으면 null */
    public String periodCompare() {
        Long d = daysEarly();
        if (d == null) return null;
        if (d >= 0) return "지금 속도면 고른 기간 안에 도착해요";
        long late = -d;
        return "지금 속도면 고른 기간보다 " + (late >= 7 ? Math.round(late / 7.0) + "주" : late + "일") + " 늦어요";
    }
    /** 현재 값이 있는지 (홈·리포트에서 진행 상황을 보여줄지) */
    public boolean hasCurrent() { return muscleGoal() ? currentFatRate != null : currentWeight != null; }
    /** "체중 감량 · 56.0kg · 8주" / "탄탄한 몸 · 체지방률 23%" */
    public String summary() {
        if (muscleGoal()) return goalType + " · 체지방률 " + (targetFatRate == null ? "첫 체성분 후 정해져요" : pct(targetFatRate));
        return goalType + " · " + kg(targetWeight) + (totalWeeks() > 0 ? " · " + totalWeeks() + "주" : "");
    }

    // ---- 비만두 단계 (11/16) ----
    // 다이어트: 체중 진행률 0/15/35/55/80/100% → 다이어트 1~6단계 (그림 img/char/diet-N.png)
    // 탄탄한 몸: 체지방률 진행률 0/20/40/60/80/100% → 근육 1~6단계 (img/char/muscle-N.png) (11/19 골격근 → 체지방률)
    // 진행률을 모르면 1단계
    private static final int[] DIET_AT = {0, 15, 35, 55, 80, 100};
    private static final int[] MUSCLE_AT = {0, 20, 40, 60, 80, 100};
    private static final String[] DIET_NAME = {"최대 체중", "과체중", "과체중 근접", "체중 감소 중", "정상 직전", "정상 체중"};
    private static final String[] DIET_SAY = {"체중 관리 시작!", "조금씩 가벼워져요!", "변화가 보여요!", "점점 가벼워져요!", "정상에 가까워요!", "건강한 몸이 돼요!"};
    private static final String[] MUSCLE_NAME = {"근육량 증가 시작", "근육 강화 중", "근육 발달 중", "근육 성장 가속", "근력 완성 직전", "최고의 비만두"};
    private static final String[] MUSCLE_SAY = {"탄탄해져요!", "근육이 붙어요!", "더 단단해져요!", "근육이 더 커져요!", "완벽한 몸에 가까워요!", "최고의 몸이에요!"};

    /** 11/19 탄탄한 몸 (예전 벌크업) */
    public boolean muscleGoal() { return "탄탄한 몸".equals(goalType); }
    /** 11/19 식단 관리 목표는 없어짐 → 항상 false (화면 호환용으로 남김) */
    public boolean fixedStage() { return false; }
    /** "diet" / "muscle" (그림 파일 이름 앞부분) */
    public String charTrack() { return muscleGoal() ? "muscle" : "diet"; }
    /** "다이어트" / "근육" (화면에 쓰는 이름) */
    public String charTrackName() { return muscleGoal() ? "근육" : "다이어트"; }
    /** 단계 계산에 쓰는 진행률 */
    public Integer charPercent() { return percent(); }
    /** 지금 단계 1~6 */
    public int charStage() {
        if (fixedStage()) return 6;
        Integer p = charPercent();
        if (p == null) return 1;
        int[] at = muscleGoal() ? MUSCLE_AT : DIET_AT;
        int s = 1;
        for (int i = 0; i < at.length; i++) if (p >= at[i]) s = i + 1;
        return s;
    }
    /** n단계가 되는 진행률 (1~6) */
    public int charAt(int n) { return (muscleGoal() ? MUSCLE_AT : DIET_AT)[n - 1]; }
    public String charName(int n) { return (muscleGoal() ? MUSCLE_NAME : DIET_NAME)[n - 1]; }
    public String charSay(int n) { return (muscleGoal() ? MUSCLE_SAY : DIET_SAY)[n - 1]; }

    public boolean late() {
        return stalled || (expectedDate != null && targetDate != null && expectedDate.isAfter(targetDate));
    }
    /** 11/18 목표일보다 며칠 빠른지 (늦으면 음수, 모르면 null) */
    public Long daysEarly() {
        return expectedDate == null || targetDate == null ? null : ChronoUnit.DAYS.between(expectedDate, targetDate);
    }
    /** 11/18 "주 0.6kg 감량 중" / "주 0.2kg 증가 중" / 11/19 탄탄한 몸 "주 체지방률 0.25%p 감소 중" */
    public String paceText() {
        if (weeklyPace == null) return "";
        if (muscleGoal()) {
            if (weeklyPace == 0) return "체지방률 변화 없음";
            return "주 체지방률 " + Math.abs(weeklyPace) + "%p " + (weeklyPace < 0 ? "감소 중" : "증가 중");
        }
        if (weeklyPace == 0) return "변화 없음";
        return "주 " + Math.abs(weeklyPace) + "kg " + (weeklyPace < 0 ? "감량 중" : "증가 중");
    }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getGoalType() { return goalType; }
    public Double getStartWeight() { return startWeight; }
    public Double getTargetWeight() { return targetWeight; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getTargetDate() { return targetDate; }
    public String getGoalStatus() { return goalStatus; }
    public Double getCurrentWeight() { return currentWeight; }
    public LocalDate getExpectedDate() { return expectedDate; }
    public Double getWeeklyPace() { return weeklyPace; }
    public boolean isStalled() { return stalled; }
    public boolean isEstimated() { return estimated; }
    public Double getStartMuscle() { return startMuscle; }
    public Double getStartFatRate() { return startFatRate; }
    public Double getTargetFatRate() { return targetFatRate; }
    public Double getCurrentFatRate() { return currentFatRate; }
    public Double getCurrentMuscle() { return currentMuscle; }
}
