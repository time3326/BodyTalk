package com.smhrd.dto;

import java.time.LocalTime;

/** 한 끼 기록 (DB: meal_log) */
public class MealDto {
    public String mealType;          // 아침 / 점심 / 저녁 / 간식
    public String foods;             // 음식 이름들 (쉼표로)
    public Integer kcal;
    public LocalTime time;
    public String source;            // 사진 / 검색

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getMealType() { return mealType; }
    public String getFoods() { return foods; }
    public Integer getKcal() { return kcal; }
    public LocalTime getTime() { return time; }
    public String getSource() { return source; }
}
