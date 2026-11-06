package com.bodytalk.dto;

import java.time.LocalTime;

/** 한 끼 기록 (DB: meal_log) */
public class MealDto {
    public String mealType;          // 아침 / 점심 / 저녁 / 간식
    public String foods;             // 음식 이름들 (쉼표로)
    public Integer kcal;
    public LocalTime time;
    public String source;            // 사진 / 검색
}
