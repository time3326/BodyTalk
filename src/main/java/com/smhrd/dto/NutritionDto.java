package com.smhrd.dto;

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

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public int getKcal() { return kcal; }
    public int getKcalGoal() { return kcalGoal; }
    public int getCarb() { return carb; }
    public int getCarbGoal() { return carbGoal; }
    public int getProtein() { return protein; }
    public int getProteinGoal() { return proteinGoal; }
    public int getFat() { return fat; }
    public int getFatGoal() { return fatGoal; }
}
