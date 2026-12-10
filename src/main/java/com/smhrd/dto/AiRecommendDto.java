package com.smhrd.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

/** AI 서버(FastAPI) /recommend 응답 + 스프링이 채운 이름·칼로리. 화면(JSP)에서 쓸 수 있게 getter도 같이 둠 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiRecommendDto {
    public List<Meal> meals = new ArrayList<>();
    public List<Exercise> exercises = new ArrayList<>();
    public String summary;
    @JsonProperty("total_kcal")
    public Integer totalKcal;          // 추천 식단 칼로리 합 (AI 서버 코드가 계산)
    public Integer proteinTargetG;     // 12/10 하루 단백질 목표(g). 탄탄한 몸만 있고 체중 감량·예전 저장 추천은 null → 화면에서 달성률을 숨김

    /** 한 끼 추천 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Meal {
        public String type;            // 아침 / 점심 / 저녁 / 간식
        @JsonProperty("food_ids")
        public List<Long> foodIds = new ArrayList<>();
        public String reason;

        // ---- 아래는 AI 응답에 없고 스프링이 채움 ----
        public List<String> foodNames = new ArrayList<>();
        public Integer kcal;           // 이 끼니 칼로리 합 (1인분 기준)
        public Integer carbsG;         // 12/10 이 끼니 탄수화물(g, 반올림). 예전 저장 추천에는 없어서 null
        public Integer proteinG;       // 이 끼니 단백질(g)
        public Integer fatG;           // 이 끼니 지방(g)

        public String getType() { return type; }
        public List<Long> getFoodIds() { return foodIds; }
        public String getReason() { return reason; }
        public List<String> getFoodNames() { return foodNames; }
        public Integer getKcal() { return kcal; }
        public Integer getCarbsG() { return carbsG; }
        public Integer getProteinG() { return proteinG; }
        public Integer getFatG() { return fatG; }
    }

    /** 운동 추천 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Exercise {
        @JsonProperty("exercise_id")
        public Long exerciseId;
        public Integer minutes;
        public String reason;

        // ---- 아래는 AI 응답에 없고 스프링이 채움 ----
        public String exerciseName;
        public String videoUrl;        // 없으면 null
        public boolean stretch;        // 스트레칭이면 true (운동 시간 합계에서 빠지고 맨 위에 나옴). 예전 저장 추천에는 없어서 false
        public Integer sets;           // 웨이트 세트 (세트×횟수 운동만, 나머지·예전 저장 추천은 null)
        public Integer reps;           // 웨이트 횟수
        public boolean fromLog;        // true면 최근 7일 내 내 기록(더 많이 한 값)을 반영한 세트·횟수

        public Long getExerciseId() { return exerciseId; }
        public Integer getMinutes() { return minutes; }
        public String getReason() { return reason; }
        public String getExerciseName() { return exerciseName; }
        public String getVideoUrl() { return videoUrl; }
        public boolean isStretch() { return stretch; }
        public Integer getSets() { return sets; }
        public Integer getReps() { return reps; }
        public boolean isFromLog() { return fromLog; }
    }

    public List<Meal> getMeals() { return meals; }
    public List<Exercise> getExercises() { return exercises; }
    public String getSummary() { return summary; }
    public Integer getTotalKcal() { return totalKcal; }
    public Integer getProteinTargetG() { return proteinTargetG; }

    // ---- 12/10 식단 영양 카드(탄단지 막대)용. 홈 화면용이라 저장하는 JSON에는 넣지 않는다 ----

    /** 모든 끼니에 탄단지 값이 있는지. 예전 저장 추천은 false → 식단 영양 카드를 숨김 */
    @JsonIgnore
    public boolean isMacroReady() {
        if (meals == null || meals.isEmpty()) return false;
        for (Meal m : meals) if (m.carbsG == null || m.proteinG == null || m.fatG == null) return false;
        return macroKcal() > 0;
    }

    @JsonIgnore
    public int getTotalCarbsG() { return meals.stream().mapToInt(m -> m.carbsG == null ? 0 : m.carbsG).sum(); }

    @JsonIgnore
    public int getTotalProteinG() { return meals.stream().mapToInt(m -> m.proteinG == null ? 0 : m.proteinG).sum(); }

    @JsonIgnore
    public int getTotalFatG() { return meals.stream().mapToInt(m -> m.fatG == null ? 0 : m.fatG).sum(); }

    /** 탄단지 칼로리 (탄수화물·단백질 1g = 4kcal, 지방 1g = 9kcal) */
    private int macroKcal() { return getTotalCarbsG() * 4 + getTotalProteinG() * 4 + getTotalFatG() * 9; }

    /** 막대 길이용 칼로리 비율(%). 퍼센트 글씨로는 보여 주지 않는다. 세 값의 합이 100이 되게 지방이 나머지를 가짐 */
    @JsonIgnore
    public int getCarbsPct() { int k = macroKcal(); return k == 0 ? 0 : (int) Math.round(getTotalCarbsG() * 4 * 100.0 / k); }

    @JsonIgnore
    public int getProteinPct() { int k = macroKcal(); return k == 0 ? 0 : (int) Math.round(getTotalProteinG() * 4 * 100.0 / k); }

    @JsonIgnore
    public int getFatPct() { return Math.max(0, 100 - getCarbsPct() - getProteinPct()); }

    /** 단백질 목표 달성률(%). 목표가 없으면(체중 감량·예전 저장 추천) null */
    @JsonIgnore
    public Integer getProteinAchievePct() {
        if (!isMacroReady() || proteinTargetG == null || proteinTargetG <= 0) return null;
        return (int) Math.round(getTotalProteinG() * 100.0 / proteinTargetG);
    }

    /** 추천 운동 시간의 합(분). 스트레칭은 뺀다. 홈 화면용이라 저장하는 JSON에는 넣지 않는다 */
    @JsonIgnore
    public int getExerciseMinutes() {
        return exercises.stream().filter(e -> !e.stretch).mapToInt(e -> e.minutes == null ? 0 : e.minutes).sum();
    }

    /** 스트레칭 시간의 합(분). 운동 시간과 따로 보여 준다 */
    @JsonIgnore
    public int getStretchMinutes() {
        return exercises.stream().filter(e -> e.stretch).mapToInt(e -> e.minutes == null ? 0 : e.minutes).sum();
    }
}
