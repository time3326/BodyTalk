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
    /** 11/18 목표보다 더 먹은 칼로리 (안 넘었으면 0) */
    public int kcalOver() { return Math.max(0, kcal - kcalGoal); }

    // ---- 11/18 탄단지 비율 (칼로리 기준: 탄·단 4kcal/g, 지 9kcal/g). 기록에 탄단지가 없으면 macroKcal() = 0 ----
    public int macroKcal() { return carb * 4 + protein * 4 + fat * 9; }
    public int carbRatio() { return macroKcal() == 0 ? 0 : Math.round(carb * 4 * 100f / macroKcal()); }
    public int proteinRatio() { return macroKcal() == 0 ? 0 : Math.round(protein * 4 * 100f / macroKcal()); }
    public int fatRatio() { return macroKcal() == 0 ? 0 : 100 - carbRatio() - proteinRatio(); }
    /** 권장(50 : 25 : 25)보다 5%p 넘게 많으면 "조금 많아요", 적으면 "조금 적어요" */
    private static String vs(int ratio, int rec) { return ratio > rec + 5 ? "조금 많아요" : ratio < rec - 5 ? "조금 적어요" : "적당해요"; }
    public String carbNote() { return vs(carbRatio(), 50); }
    public String proteinNote() { return vs(proteinRatio(), 25); }
    public String fatNote() { return vs(fatRatio(), 25); }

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
