package com.bodytalk.dto;

/** 하루 영양 합계와 목표 (meal_log 집계 + 목표 섭취량 계산) */
public class NutritionDto {
    public int kcal, kcalGoal;
    public int carb, carbGoal;
    public int protein, proteinGoal;
    public int fat, fatGoal;

    private static int pct(int v, int g) { return g == 0 ? 0 : Math.min(100, v * 100 / g); }
    public int kcalPct() { return pct(kcal, kcalGoal); }
    public int carbPct() { return pct(carb, carbGoal); }
    public int proteinPct() { return pct(protein, proteinGoal); }
    public int fatPct() { return pct(fat, fatGoal); }
    public int kcalLeft() { return Math.max(0, kcalGoal - kcal); }
}
