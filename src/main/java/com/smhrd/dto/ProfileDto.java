package com.smhrd.dto;

/** 생활 패턴 · 코칭 제약 (DB: member_profile) */
public class ProfileDto {
    public String activityLevel;     // 가볍게 / 보통 / 집중
    public Integer weeklyWorkout;
    public Integer dailyMealCount;
    public String coachingScope;     // 식단+운동 / 식단만 / 운동만 (DB 칸 아직 없음)
    public java.util.List<String> avoidFoods = new java.util.ArrayList<>(); // 못 먹는 음식 (member_preference AVOID_FOOD)
    public java.util.List<String> avoidExercises = new java.util.ArrayList<>(); // 못 하는 운동 (member_preference AVOID_EXERCISE)

    public String exercisePlace = "모두";   // 운동 장소 (member_preference EXERCISE_PLACE): 집/야외/헬스장/모두

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getActivityLevel() { return activityLevel; }
    public Integer getWeeklyWorkout() { return weeklyWorkout; }
    public Integer getDailyMealCount() { return dailyMealCount; }
    public String getCoachingScope() { return coachingScope; }
    public java.util.List<String> getAvoidFoods() { return avoidFoods; }
    public java.util.List<String> getAvoidExercises() { return avoidExercises; }
    public String getExercisePlace() { return exercisePlace; }
}
