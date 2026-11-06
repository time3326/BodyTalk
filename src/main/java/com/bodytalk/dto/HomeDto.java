package com.bodytalk.dto;

import java.util.ArrayList;
import java.util.List;

/** 홈 화면에 필요한 값 묶음. 모두 DB에서 채운다. 값이 없으면 null/빈 목록 → 화면은 빈 상태로 보여 준다. */
public class HomeDto {
    public MemberDto member;
    public GoalDto goal;
    public BodyCompDto lastBody;     // 가장 최근 측정
    public BodyCompDto prevBody;     // 그 직전 측정 (근손실 비교)
    public NutritionDto nutrition;   // 오늘 식단 합계
    public int mealsToday;
    public int exerciseMinToday;
    public Integer exerciseGoalMin;
    public CoachItemDto todayCoaching; // 오늘의 코칭 (content=본문, note=근거)
    public ChatDto lastChat;
    public List<CoachItemDto> todayPlan = new ArrayList<>();

    public boolean firstUse() { return lastBody == null && mealsToday == 0 && exerciseMinToday == 0; }

    public Double muscleDiff() {
        if (lastBody == null || prevBody == null || lastBody.skeletalMuscle == null || prevBody.skeletalMuscle == null) return null;
        return Math.round((lastBody.skeletalMuscle - prevBody.skeletalMuscle) * 10) / 10.0;
    }
    /** 근손실 경고 기준: 기본 -0.5kg, 약 복용 중 -0.3kg */
    public double warnLimit() { return member != null && member.onMedication() ? -0.3 : -0.5; }
    public boolean muscleWarn() { Double d = muscleDiff(); return d != null && d <= warnLimit(); }
}
