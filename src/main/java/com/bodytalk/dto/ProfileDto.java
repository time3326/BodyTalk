package com.bodytalk.dto;

/** 생활 패턴 · 코칭 제약 (DB: member_profile) */
public class ProfileDto {
    public String activityLevel;     // 가볍게 / 보통 / 집중
    public Integer weeklyWorkout;
    public Integer dailyMealCount;
    public String coachingScope;     // 식단+운동 / 식단만 / 운동만 (DB 칸 아직 없음)
    public String environment;       // 집 / 헬스장 / 야외 (has_equipment)
    public Boolean hasRoutine;       // 지금 하는 루틴 유무 (DB 칸 아직 없음)
    public java.util.List<String> avoidFoods = new java.util.ArrayList<>(); // 못 먹는 음식
}
