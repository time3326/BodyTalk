package com.smhrd.dto;

/** 생활 패턴 · 코칭 제약 (DB: member_profile) */
public class ProfileDto {
    public String activityLevel;     // 가볍게 / 보통 / 집중
    public Integer weeklyWorkout;
    public Integer dailyMealCount;
    public String coachingScope;     // 식단+운동 / 식단만 / 운동만 (DB 칸 아직 없음)
    public String environment;       // 집 / 헬스장 / 야외 (has_equipment)
    public Boolean hasRoutine;       // 지금 하는 루틴 유무 (DB 칸 아직 없음)
    public java.util.List<String> avoidFoods = new java.util.ArrayList<>(); // 못 먹는 음식

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getActivityLevel() { return activityLevel; }
    public Integer getWeeklyWorkout() { return weeklyWorkout; }
    public Integer getDailyMealCount() { return dailyMealCount; }
    public String getCoachingScope() { return coachingScope; }
    public String getEnvironment() { return environment; }
    public Boolean getHasRoutine() { return hasRoutine; }
    public java.util.List<String> getAvoidFoods() { return avoidFoods; }
}
