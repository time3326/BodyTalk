package com.smhrd.dto;

import java.util.ArrayList;
import java.util.List;

/** 홈 화면에 필요한 값 묶음. 모두 DB에서 채운다. 값이 없으면 null/빈 목록 → 화면은 빈 상태로 보여 준다. */
public class HomeDto {
    public MemberDto member;
    public GoalDto goal;
    public BodyCompDto lastBody;     // 가장 최근 측정
    public BodyCompDto prevBody;     // 그 직전 측정 (근손실 경고 비교)
    public BodyCompDto firstBody;    // 가장 처음 측정 (근손실 체크: 시작 → 최근 변화량)
    public BodyCompDto lastReal;     // 불러오기(COPY)가 아닌 가장 최근 직접 측정 (7일 알림 기준)
    public NutritionDto nutrition;   // 오늘 식단 합계
    public int mealsToday;
    public int mealKcalToday;        // 오늘 식단 칼로리 합
    public List<MealDto> mealList = new ArrayList<>();         // 오늘 식단 (끼니별)
    public List<ExerciseDto> exerciseList = new ArrayList<>(); // 오늘 운동
    public int exerciseMinToday;
    public Integer exerciseGoalMin;
    public CoachItemDto todayCoaching; // 오늘의 코칭 (content=본문, note=근거)
    public ChatDto lastChat;
    public List<CoachItemDto> todayPlan = new ArrayList<>();

    public boolean firstUse() { return lastBody == null && mealsToday == 0 && exerciseMinToday == 0; }

    /** 오늘 날짜 체성분이 있는지 (홈 추천 조건) */
    public boolean bodyToday() { return lastBody != null && lastBody.measuredToday(); }
    /** 11/19 최근 7일 안 체성분이 있는지 (홈 자동 추천 조건. 체성분은 일주일에 한 번 잼) */
    public boolean bodyRecent() { return lastBody != null && !lastBody.expired(); }
    /** 직접 측정한 지 7일이 지나 새로 측정해야 하는지 */
    public boolean remeasureDue() { return lastReal != null && lastReal.expired(); }

    public Double muscleDiff() {
        if (lastBody == null || prevBody == null || lastBody.skeletalMuscle == null || prevBody.skeletalMuscle == null) return null;
        return Math.round((lastBody.skeletalMuscle - prevBody.skeletalMuscle) * 10) / 10.0;
    }
    /** 첫 측정 → 최근 측정 골격근량 변화량 (kg). 측정이 2번 미만이거나 값이 없으면 null */
    public Double muscleChangeSinceStart() {
        if (lastBody == null || firstBody == null || lastBody.skeletalMuscle == null || firstBody.skeletalMuscle == null) return null;
        return Math.round((lastBody.skeletalMuscle - firstBody.skeletalMuscle) * 10) / 10.0;
    }
    /** 근손실 경고 기준: 기본 -0.5kg, 약 복용 중 -0.3kg */
    public double warnLimit() { return member != null && member.onMedication() ? -0.3 : -0.5; }
    public boolean muscleWarn() { Double d = muscleDiff(); return d != null && d <= warnLimit(); }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public MemberDto getMember() { return member; }
    public GoalDto getGoal() { return goal; }
    public BodyCompDto getLastBody() { return lastBody; }
    public BodyCompDto getPrevBody() { return prevBody; }
    public BodyCompDto getFirstBody() { return firstBody; }
    public BodyCompDto getLastReal() { return lastReal; }
    public NutritionDto getNutrition() { return nutrition; }
    public int getMealsToday() { return mealsToday; }
    public int getMealKcalToday() { return mealKcalToday; }
    public List<MealDto> getMealList() { return mealList; }
    public List<ExerciseDto> getExerciseList() { return exerciseList; }
    public int getExerciseMinToday() { return exerciseMinToday; }
    public Integer getExerciseGoalMin() { return exerciseGoalMin; }
    public CoachItemDto getTodayCoaching() { return todayCoaching; }
    public ChatDto getLastChat() { return lastChat; }
    public List<CoachItemDto> getTodayPlan() { return todayPlan; }
}
