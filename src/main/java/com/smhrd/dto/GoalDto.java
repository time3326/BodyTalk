package com.smhrd.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 목표 (DB: member_goal) */
public class GoalDto {
    public String goalType;          // 다이어트 / 벌크업 / 식단 관리
    public Double startWeight;
    public Double targetWeight;
    public LocalDate startDate;
    public LocalDate targetDate;
    public String goalStatus;
    public Double currentWeight;     // 최근 body_composition.weight
    public LocalDate expectedDate;   // 현재 속도로 계산한 예상 도달일 (백엔드 계산)
    public Double weeklyPace;        // 최근 주당 변화량 kg (11/18 PageDataService.pace, 벌크업은 골격근)
    public boolean stalled;          // 11/18 목표 쪽으로 안 가고 있음 (예상 도달일 계산 불가)
    public Double startMuscle;       // member_goal.start_muscle_mass (11/16 비만두 단계용)
    public Double targetMuscle;      // member_goal.target_muscle_mass (벌크업 목표 골격근)
    public Double currentMuscle;     // 최근 body_composition.skeletal_muscle_mass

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
    /** 골격근 진행률 0~100 (벌크업). 시작·목표·현재 골격근 중 하나라도 없으면 null */
    public Integer musclePercent() {
        if (startMuscle == null || targetMuscle == null || currentMuscle == null) return null;
        double total = targetMuscle - startMuscle;
        if (total <= 0) return currentMuscle >= targetMuscle ? 100 : 0;
        double p = (currentMuscle - startMuscle) / total;
        return (int) Math.round(Math.max(0, Math.min(1, p)) * 100);
    }
    public Double muscleRemaining() {
        if (currentMuscle == null || targetMuscle == null) return null;
        return Math.round(Math.max(0, targetMuscle - currentMuscle) * 10) / 10.0;
    }

    // ---- 비만두 단계 (11/16) ----
    // 다이어트: 체중 진행률 0/15/35/55/80/100% → 다이어트 1~6단계 (그림 img/char/diet-N.png)
    // 벌크업: 골격근 진행률 0/20/40/60/80/100% → 근육 1~6단계 (img/char/muscle-N.png)
    // 식단 관리: 다이어트 6단계 고정. 진행률을 모르면 1단계
    private static final int[] DIET_AT = {0, 15, 35, 55, 80, 100};
    private static final int[] MUSCLE_AT = {0, 20, 40, 60, 80, 100};
    private static final String[] DIET_NAME = {"최대 체중", "과체중", "과체중 근접", "체중 감소 중", "정상 직전", "정상 체중"};
    private static final String[] DIET_SAY = {"체중 관리 시작!", "조금씩 가벼워져요!", "변화가 보여요!", "점점 가벼워져요!", "정상에 가까워요!", "건강한 몸이 돼요!"};
    private static final String[] MUSCLE_NAME = {"근육량 증가 시작", "근육 강화 중", "근육 발달 중", "근육 성장 가속", "근력 완성 직전", "최고의 비만두"};
    private static final String[] MUSCLE_SAY = {"탄탄해져요!", "근육이 붙어요!", "더 단단해져요!", "근육이 더 커져요!", "완벽한 몸에 가까워요!", "최고의 몸이에요!"};

    public boolean muscleGoal() { return "벌크업".equals(goalType); }
    public boolean fixedStage() { return "식단 관리".equals(goalType); }
    /** "diet" / "muscle" (그림 파일 이름 앞부분) */
    public String charTrack() { return muscleGoal() ? "muscle" : "diet"; }
    /** "다이어트" / "근육" (화면에 쓰는 이름) */
    public String charTrackName() { return muscleGoal() ? "근육" : "다이어트"; }
    /** 단계 계산에 쓰는 진행률 */
    public Integer charPercent() { return muscleGoal() ? musclePercent() : progressPercent(); }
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
    /** 11/18 "주 0.6kg 감량 중" / "주 0.2kg 증가 중" */
    public String paceText() {
        if (weeklyPace == null) return "";
        String what = muscleGoal() ? "골격근 " : "";
        if (weeklyPace == 0) return what + "변화 없음";
        return "주 " + what + Math.abs(weeklyPace) + "kg " + (weeklyPace < 0 ? "감량 중" : "증가 중");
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
    public Double getStartMuscle() { return startMuscle; }
    public Double getTargetMuscle() { return targetMuscle; }
    public Double getCurrentMuscle() { return currentMuscle; }
}
