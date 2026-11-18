package com.smhrd.service;

import com.smhrd.dto.AiRecommendDto;
import com.smhrd.dto.BodyCompDto;
import com.smhrd.dto.GoalDto;
import com.smhrd.dto.MemberDto;
import com.smhrd.dto.ProfileDto;
import com.smhrd.entity.ExerciseDb;
import com.smhrd.entity.ExerciseLog;
import com.smhrd.entity.FoodDb;
import com.smhrd.entity.MealLog;
import com.smhrd.repository.ExerciseDbRepository;
import com.smhrd.repository.ExerciseLogRepository;
import com.smhrd.repository.FoodDbRepository;
import com.smhrd.repository.MealLogRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 식단·운동 추천 (스프링 → AI 서버).
 * 스프링이 하는 일: 회원·목표·체성분·목표 칼로리·최근 7일 식단/운동 기록 모으기,
 *                  DB에서 후보 음식·운동 고르기(약 복용자 금지 음식 제외),
 *                  AI 응답이 후보 안에서만 나왔는지 확인하고 이름·칼로리 채우기
 * AI 서버가 하는 일: 후보 중에서 골라 하루 식단·운동 구성 + 이유 설명
 * 개인정보 최소화: 아이디·닉네임·복용 약 정보는 AI 서버로 보내지 않는다.
 */
@Service
public class RecommendService {

    // ---- 후보 고르는 기준 (필요하면 숫자만 바꾸면 됨) ----
    private static final int MAX_FOODS = 90;             // AI에게 보낼 후보 음식 수 (많을수록 느리고 비용이 늘어남)
    private static final int FOODS_PER_CATEGORY = 10;    // 한 분류에서 최대 몇 개까지
    private static final int MIN_FOOD_KCAL = 30;         // 1인분 칼로리가 이 범위 밖이면 후보에서 뺌
    private static final int MAX_FOOD_KCAL = 800;
    /** 식사 추천에서 뺄 음식 분류 (예: 과자, 주류). food_category 값과 똑같이 적기. 분류를 확인한 뒤 채우면 됨 */
    private static final Set<String> EXCLUDE_FOOD_CATEGORIES = Set.of();

    private static final int MAX_EXERCISES = 40;
    private static final int EXERCISES_PER_CATEGORY = 10;

    /** 하루 운동 총 시간(분)과 최소 운동 개수. AI 서버에도 보내고, 어긋나면 스프링에서 맞춘다 */
    private static final int DAILY_EXERCISE_MINUTES = 60;
    private static final int MIN_EXERCISES = 3;

    /** AI에게 알려 줄 최근 기록 기간(일) */
    private static final int RECENT_DAYS = 7;

    private final PageDataService data;
    private final DailyService daily;
    private final AiServerClient ai;
    private final FoodDbRepository foods;
    private final ExerciseDbRepository exercises;
    private final MealLogRepository mealLogs;
    private final ExerciseLogRepository exerciseLogs;

    public RecommendService(PageDataService data, DailyService daily, AiServerClient ai,
                            FoodDbRepository foods, ExerciseDbRepository exercises,
                            MealLogRepository mealLogs, ExerciseLogRepository exerciseLogs) {
        this.data = data;
        this.daily = daily;
        this.ai = ai;
        this.foods = foods;
        this.exercises = exercises;
        this.mealLogs = mealLogs;
        this.exerciseLogs = exerciseLogs;
    }

    /**
     * 오늘 하루 추천 받기.
     * 준비가 안 된 회원이면 IllegalStateException(화면에 보여 줄 문장), AI 서버·응답 문제면 AiServerException
     */
    public AiRecommendDto recommend(String memberId) {
        MemberDto m = data.member(memberId);
        if (m == null) throw new IllegalStateException("회원 정보를 찾을 수 없어요");

        List<BodyCompDto> bodies = data.bodyHistory(memberId);
        if (bodies.isEmpty()) throw new IllegalStateException("체성분을 먼저 기록해 주세요");
        // 추천은 오늘 날짜 체성분이 있을 때만 (최근 값 불러오기로 오늘 기록을 만들 수 있다)
        if (!bodies.get(0).measuredToday())
            throw new IllegalStateException("오늘 체성분을 입력해 주세요 (최근 값 불러오기로 바로 입력할 수 있어요)");

        // 목표 칼로리: DailyService와 같은 계산(기초대사량 × 활동계수, 목표별 가감)을 그대로 사용
        Integer target = daily.view(memberId).kcalTarget;
        if (target == null) throw new IllegalStateException("기초대사량이 있는 체성분 기록이 필요해요");

        ProfileDto p = data.profile(memberId);
        boolean excludeDietDrug = avoidDietDrugFoods(m);
        List<String> avoidFoods = data.avoidFoods(memberId);           // AI 코치 화면에서 저장한 못 먹는 음식
        List<String> avoidExercises = data.avoidExercises(memberId);   // 못 하는 운동

        List<Map<String, Object>> foodList = pickFoods(excludeDietDrug, avoidFoods);
        List<ExerciseDb> exerciseList = pickExercises(avoidExercises);

        AiRecommendDto res = ai.recommend(buildRequest(m, data.goal(memberId), bodies.get(0), p, target,
                foodList, toExerciseMaps(exerciseList),
                recentMeals(memberId), recentExercises(memberId)));
        verifyAndFill(res, foodList, exerciseList, excludeDietDrug);
        if (!isDietOnly(p)) fitExercises(res, exerciseList);   // 코칭 범위가 '식단만'이면 운동은 건드리지 않음
        return res;
    }

    /** 다이어트약을 지금 쓰는 회원이면 true → 피해야 할 음식은 후보에서 뺀다 (중단·다른 약·약 없음은 전체 음식) */
    private static boolean avoidDietDrugFoods(MemberDto m) {
        boolean dietDrug = "DIET_DRUG".equals(m.medicationType) || "OBESITY".equals(m.medicationType);
        return dietDrug && "USING".equals(m.medicationStatus);
    }

    /** AI 서버로 보낼 JSON (키 이름은 FastAPI 쪽 RecommendRequest와 같게) */
    private Map<String, Object> buildRequest(MemberDto m, GoalDto g, BodyCompDto b, ProfileDto p, int target,
                                             List<Map<String, Object>> foodList,
                                             List<Map<String, Object>> exerciseList,
                                             List<Map<String, Object>> recentMeals,
                                             List<Map<String, Object>> recentExercises) {
        Map<String, Object> req = new LinkedHashMap<>();

        // 개인정보 최소화: 아이디·닉네임·복용 약 정보는 AI에게 보내지 않음 (약 복용자 처리는 스프링이 후보에서 끝냄)
        Map<String, Object> member = new LinkedHashMap<>();
        member.put("gender", m.gender);
        if (m.birthDate != null) member.put("age", Period.between(m.birthDate, LocalDate.now()).getYears());
        req.put("member", member);

        req.put("goal", goalLabel(g));

        Map<String, Object> body = new LinkedHashMap<>();
        putIfNotNull(body, "weight_kg", b.weight);
        putIfNotNull(body, "skeletal_muscle_kg", b.skeletalMuscle);
        putIfNotNull(body, "body_fat_kg", b.bodyFatMass);
        putIfNotNull(body, "body_fat_rate", b.bodyFatRate);
        putIfNotNull(body, "bmi", b.bmi);
        putIfNotNull(body, "bmr", b.bmr);
        req.put("body", body);

        if (p != null) {
            Map<String, Object> profile = new LinkedHashMap<>();
            putIfNotNull(profile, "daily_meal_count", p.dailyMealCount);
            putIfNotNull(profile, "weekly_workout", p.weeklyWorkout);
            putIfNotNull(profile, "coaching_scope", p.coachingScope);
            req.put("profile", profile);
        }

        req.put("target_kcal", target);
        req.put("summary_max_chars", 30);   // 11/18 홈 코치 한마디 길이: summary는 공백 포함 30자 이내 한 문장 (AI 서버 프롬프트에서 읽어야 적용됨)
        if (!isDietOnly(p)) {
            req.put("exercise_total_minutes", DAILY_EXERCISE_MINUTES);   // 하루 운동 합계 1시간
            req.put("min_exercises", MIN_EXERCISES);                     // 3가지 이상
        }
        req.put("recent_meals", recentMeals);            // 최근 7일 식단 (없으면 빈 목록)
        req.put("recent_exercises", recentExercises);    // 최근 7일 운동 (없으면 빈 목록)
        req.put("candidate_foods", foodList);
        req.put("candidate_exercises", exerciseList);
        return req;
    }

    /** 목표 종류 → AI 서버 프롬프트가 쓰는 말 (감량 / 유지 / 증량) */
    private static String goalLabel(GoalDto g) {
        if (g == null || g.goalType == null) return "유지";
        String t = g.goalType;
        if (t.contains("다이어트") || t.contains("감량")) return "감량";
        if (t.contains("벌크업") || t.contains("근육")) return "증량";
        return "유지";
    }

    // ───────────── 최근 7일 기록 요약 (meal_log, exercise_log) ─────────────

    /** 최근 7일 식단: 날짜·끼니·음식 이름·kcal (아이디 등 개인정보 없음) */
    private List<Map<String, Object>> recentMeals(String memberId) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(RECENT_DAYS - 1);
        List<Map<String, Object>> out = new ArrayList<>();
        for (MealLog m : mealLogs.findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(memberId, from, to)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", m.getLogDate().toString());
            row.put("meal_type", m.getMealType());
            row.put("name", m.getFoodName());
            if (m.getCalories() != null) row.put("kcal", m.getCalories().intValue());
            out.add(row);
        }
        return out;
    }

    /** 최근 7일 운동: 날짜·운동 이름·분 */
    private List<Map<String, Object>> recentExercises(String memberId) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(RECENT_DAYS - 1);
        List<Map<String, Object>> out = new ArrayList<>();
        for (ExerciseLog e : exerciseLogs.findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(memberId, from, to)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", e.getLogDate().toString());
            row.put("name", e.getExerciseName());
            if (e.getDurationMin() != null) row.put("minutes", e.getDurationMin().intValue());
            out.add(row);
        }
        return out;
    }

    // ───────────── 후보 음식 (food_db) ─────────────

    /**
     * 후보 음식 고르기. 약 복용자면 avoid_for_diet_drug=0(괜찮음)인 음식만 쓴다. 1(금지)과 NULL(모름)은 DB에서부터 뺀다.
     * 매번 섞어서 고르고, 분류별로 개수를 제한해 한 분류로 쏠리지 않게 한다.
     */
    private List<Map<String, Object>> pickFoods(boolean excludeDietDrug, List<String> avoid) {
        List<FoodDb> all = new ArrayList<>(excludeDietDrug ? foods.findByAvoidForDietDrugFalse() : foods.findAll());
        Collections.shuffle(all);

        List<Map<String, Object>> picked = new ArrayList<>();
        Map<String, Integer> perCategory = new HashMap<>();
        for (FoodDb f : all) {
            if (picked.size() >= MAX_FOODS) break;
            if (EXCLUDE_FOOD_CATEGORIES.contains(f.getFoodCategory())) continue;
            if (containsAny(f.getFoodName(), avoid)) continue;

            BigDecimal portion = portionOf(f);
            int kcal = kcalOf(f, portion);
            if (kcal < MIN_FOOD_KCAL || kcal > MAX_FOOD_KCAL) continue;

            int n = perCategory.getOrDefault(f.getFoodCategory(), 0);
            if (n >= FOODS_PER_CATEGORY) continue;
            perCategory.put(f.getFoodCategory(), n + 1);
            picked.add(foodMap(f, portion, kcal));
        }
        if (picked.size() < 3) throw new IllegalStateException("추천에 쓸 음식 데이터가 부족해요");
        return picked;
    }

    /** 1인분 용량. 없으면 영양성분 기준량(100g)을 1인분으로 본다 */
    private static BigDecimal portionOf(FoodDb f) {
        BigDecimal p = f.getPortionSize();
        return p != null && p.signum() > 0 ? p : f.getServingSizeG();
    }

    /** 1인분 칼로리 = 기준량당 칼로리 × 1인분 ÷ 기준량. 계산할 수 없으면 -1 */
    private static int kcalOf(FoodDb f, BigDecimal portion) {
        BigDecimal base = f.getServingSizeG();
        if (f.getCalories() == null || base == null || base.signum() <= 0 || portion == null) return -1;
        return f.getCalories().multiply(portion).divide(base, 0, RoundingMode.HALF_UP).intValue();
    }

    private static double nutrient(BigDecimal v, BigDecimal portion, BigDecimal base) {
        if (v == null) return 0.0;
        return v.multiply(portion).divide(base, 1, RoundingMode.HALF_UP).doubleValue();
    }

    private static Map<String, Object> foodMap(FoodDb f, BigDecimal portion, int kcal) {
        BigDecimal base = f.getServingSizeG();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("food_id", f.getFoodId());
        m.put("name", f.getFoodName());
        m.put("category", f.getFoodCategory());
        m.put("amount", portion.stripTrailingZeros().toPlainString() + f.getServingUnit());   // 예: 150g
        m.put("kcal", kcal);                                                                   // 1인분 기준
        m.put("protein_g", nutrient(f.getProtein(), portion, base));
        m.put("carbs_g", nutrient(f.getCarbs(), portion, base));
        m.put("fat_g", nutrient(f.getFat(), portion, base));
        return m;
    }

    // ───────────── 후보 운동 (exercise_db) ─────────────

    private List<ExerciseDb> pickExercises(List<String> avoid) {
        List<ExerciseDb> all = new ArrayList<>(exercises.findAll());
        Collections.shuffle(all);

        List<ExerciseDb> picked = new ArrayList<>();
        Map<String, Integer> perCategory = new HashMap<>();
        for (ExerciseDb e : all) {
            if (picked.size() >= MAX_EXERCISES) break;
            if (containsAny(e.getExerciseName(), avoid)) continue;
            int n = perCategory.getOrDefault(e.getCategory(), 0);
            if (n >= EXERCISES_PER_CATEGORY) continue;
            perCategory.put(e.getCategory(), n + 1);
            picked.add(e);
        }
        if (picked.isEmpty()) throw new IllegalStateException("추천에 쓸 운동 데이터가 없어요");
        return picked;
    }

    private static List<Map<String, Object>> toExerciseMaps(List<ExerciseDb> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ExerciseDb e : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("exercise_id", e.getExerciseId());
            m.put("name", e.getExerciseName());
            m.put("category", e.getCategory());
            putIfNotNull(m, "body_part", e.getBodyPart());
            putIfNotNull(m, "place", e.getPlace());
            if (e.getMet() != null) m.put("met", e.getMet().doubleValue());
            putIfNotNull(m, "default_minutes", e.getDefaultMinutes());
            out.add(m);
        }
        return out;
    }

    // ───────────── AI 응답 확인 · 이름 채우기 ─────────────

    /**
     * 1) AI가 후보에 없는 음식·운동을 쓰지 않았는지 확인 (AI 서버도 확인하지만 스프링에서 한 번 더)
     * 2) 약 복용자면 추천 음식이 금지 음식이 아닌지 DB에서 한 번 더 확인
     * 3) 화면에 보여 줄 음식·운동 이름, 끼니 칼로리, 영상 URL 채우기
     */
    private void verifyAndFill(AiRecommendDto res, List<Map<String, Object>> foodList,
                               List<ExerciseDb> exerciseList, boolean excludeDietDrug) {
        Map<Long, String> names = new HashMap<>();
        Map<Long, Integer> kcals = new HashMap<>();
        for (Map<String, Object> f : foodList) {
            long id = ((Number) f.get("food_id")).longValue();
            names.put(id, (String) f.get("name"));
            kcals.put(id, ((Number) f.get("kcal")).intValue());
        }

        Set<Integer> usedFoodIds = new HashSet<>();
        for (AiRecommendDto.Meal meal : res.meals) {
            int sum = 0;
            for (Long id : meal.foodIds) {
                String name = names.get(id);
                if (name == null) throw new AiServerException("추천에 후보에 없는 음식이 들어 있어요 (food_id=" + id + ")");
                meal.foodNames.add(name);
                sum += kcals.get(id);
                usedFoodIds.add(id.intValue());
            }
            meal.kcal = sum;
        }

        // 하루 총 권장 섭취량 = 추천한 끼니 칼로리를 다 더한 값 (AI 값 대신 후보 음식 칼로리로 직접 계산)
        res.totalKcal = res.meals.stream().mapToInt(x -> x.kcal == null ? 0 : x.kcal).sum();

        if (excludeDietDrug && !usedFoodIds.isEmpty()) {
            for (FoodDb f : foods.findAllById(usedFoodIds)) {
                if (!Boolean.FALSE.equals(f.getAvoidForDietDrug())) {   // 0만 통과, 1(금지)·NULL(모름)은 막음
                    throw new AiServerException("약 복용 중 피해야 하거나 확인되지 않은 음식이 추천에 들어 있어요 (" + f.getFoodName() + ")");
                }
            }
        }

        Map<Long, ExerciseDb> byId = new HashMap<>();
        for (ExerciseDb e : exerciseList) byId.put(e.getExerciseId().longValue(), e);
        for (AiRecommendDto.Exercise ex : res.exercises) {
            ExerciseDb e = byId.get(ex.exerciseId);
            if (e == null) throw new AiServerException("추천에 후보에 없는 운동이 들어 있어요 (exercise_id=" + ex.exerciseId + ")");
            ex.exerciseName = e.getExerciseName();
            ex.videoUrl = e.getVideoUrl();
        }
    }

    // ───────────── 하루 운동 1시간 · 3가지 이상 맞추기 ─────────────

    private static boolean isDietOnly(ProfileDto p) {
        return p != null && "DIET".equals(p.coachingScope);
    }

    /**
     * 운동 추천을 '3가지 이상, 합계 60분'으로 맞춘다.
     * 1) 3가지 미만이면 후보(못 하는 운동은 이미 뺀 목록)에서 더한다
     * 2) 합계가 60분이 아니면 비율대로 5분 단위로 조정하고, 남는 차이는 가장 긴 운동에 얹는다
     */
    private void fitExercises(AiRecommendDto res, List<ExerciseDb> candidates) {
        Set<Long> used = new HashSet<>();
        for (AiRecommendDto.Exercise ex : res.exercises) used.add(ex.exerciseId);
        for (ExerciseDb e : candidates) {
            if (res.exercises.size() >= MIN_EXERCISES) break;
            if (!used.add(e.getExerciseId().longValue())) continue;
            AiRecommendDto.Exercise ex = new AiRecommendDto.Exercise();
            ex.exerciseId = e.getExerciseId().longValue();
            ex.exerciseName = e.getExerciseName();
            ex.videoUrl = e.getVideoUrl();
            ex.minutes = RecordService.defaultMinutes(e);
            ex.reason = "하루 운동 3가지, 총 1시간을 채우기 위해 더했어요";
            res.exercises.add(ex);
        }
        if (res.exercises.isEmpty()) return;

        int sum = 0;
        for (AiRecommendDto.Exercise ex : res.exercises) {
            if (ex.minutes == null || ex.minutes <= 0) ex.minutes = 10;
            sum += ex.minutes;
        }
        if (sum == DAILY_EXERCISE_MINUTES) return;

        int newSum = 0;
        AiRecommendDto.Exercise longest = null;
        for (AiRecommendDto.Exercise ex : res.exercises) {
            int m = (int) Math.round(ex.minutes * (double) DAILY_EXERCISE_MINUTES / sum / 5.0) * 5;
            ex.minutes = Math.max(5, m);
            newSum += ex.minutes;
            if (longest == null || ex.minutes > longest.minutes) longest = ex;
        }
        longest.minutes = Math.max(5, longest.minutes + (DAILY_EXERCISE_MINUTES - newSum));
    }

    // ───────────── 작은 도구 ─────────────

    private static boolean containsAny(String name, List<String> words) {
        if (name == null || words == null) return false;
        for (String w : words) {
            if (w != null && !w.isBlank() && name.contains(w.trim())) return true;
        }
        return false;
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) map.put(key, value);
    }
}
