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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
    // 끼니 4개: 화면·AI에 쓰는 이름 / food_db.meal_types·meal_log에 쓰는 코드 / 하루 칼로리 중 차지하는 비율 (합 100%)
    private static final String[] MEAL_KO = {"아침", "점심", "저녁", "간식"};
    private static final String[] MEAL_CODE = {"BREAKFAST", "LUNCH", "DINNER", "SNACK"};
    private static final double[] MEAL_RATIO = {0.25, 0.35, 0.30, 0.10};
    private static final int[] FOODS_PER_MEAL = {20, 25, 25, 20};   // 끼니마다 AI에게 보낼 후보 음식 수 (합계 90. 많을수록 느리고 비용이 늘어남)
    private static final int FOODS_PER_CATEGORY_PER_MEAL = 6;       // 한 끼니 후보에서 한 분류가 최대 몇 개까지
    private static final int MIN_FOODS_PER_MEAL = 3;                // 한 끼니 후보가 이보다 적으면 추천하지 않음
    private static final double MEAL_FOOD_MAX_RATIO = 1.3;          // 음식 하나가 그 끼니 목표 칼로리의 130%를 넘으면 그 끼니 후보에서 뺌
    private static final int MIN_FOOD_KCAL = 30;         // 1인분 칼로리가 이 범위 밖이면 후보에서 뺌
    private static final int MAX_FOOD_KCAL = 800;
    /** 식사 추천에서 뺄 음식 분류 (예: 과자, 주류). food_category 값과 똑같이 적기. 분류를 확인한 뒤 채우면 됨 */
    private static final Set<String> EXCLUDE_FOOD_CATEGORIES = Set.of();

    // ---- 목표별 식단 방향 (체중 감량 = 저칼로리 / 탄탄한 몸 = 고단백) ----
    private static final String FOCUS_LOW_KCAL = "저칼로리";
    private static final String FOCUS_HIGH_PROTEIN = "고단백";
    private static final double LOW_DENSITY_KCAL_PER_G = 1.5;     // 저칼로리 음식: 1g당 열량이 이 값 이하 (예: 국·나물·생선·두부·샐러드)
    private static final double HIGH_PROTEIN_RATIO = 0.25;        // 고단백 음식: 열량 중 단백질(g×4kcal) 비율이 이 값 이상
    private static final double PROTEIN_G_PER_KG = 1.6;           // 탄탄한 몸: 하루 단백질 목표 = 체중 × 1.6g

    private static final int MAX_EXERCISES = 50;
    private static final int EXERCISES_PER_CATEGORY = 20;   // 근력이 20개라 전부 후보에 들어가야 120분 웨이트 위주를 채울 수 있음

    /** exercise_db.category 값. 스트레칭·웨이트(근력·맨몸)가 아닌 분류는 유산소로 본다 */
    private static final String CAT_STRETCH = "스트레칭";
    private static final Set<String> CAT_WEIGHT = Set.of("근력", "맨몸");

    /** 서로 다른 운동 최소 개수(스트레칭 제외). AI 서버에도 보낸다. 하루 운동 시간은 회원이 고르지 않고 60~120분 안에서 추천이 정한다 */
    private static final int MIN_EXERCISES = 3;
    /** 하루 운동 합계(스트레칭 제외): 60분 이상 ~ 120분 이하 (회원이 시간을 고르지 않고, 추천이 이 범위 안에서 정함) */
    private static final int MIN_TOTAL_MINUTES = 60;
    private static final int MAX_TOTAL_MINUTES = 120;
    /** 운동 장소 선택 값. "모두"(기본)는 장소 필터 없이 추천 */
    public static final String PLACE_ALL = "모두";
    private static final int STRETCH_COUNT = 2;         // 맨 위에 넣을 스트레칭 종목 수 (exercise_db에 있는 만큼)
    // 유산소는 1개만, 목표별로 하루 운동의 몇 분의 몇을 쓸지 (60분 기준 체중 감량 40분 · 탄탄한 몸 20분, 나머지는 웨이트). 120분이면 같은 비율로 늘어남
    private static final double CARDIO_SHARE_LOSS = 2.0 / 3;
    private static final double CARDIO_SHARE_FIRM = 1.0 / 3;
    private static final double CARDIO_SHARE_OTHER = 0.5;

    /** AI에게 알려 줄 최근 기록 기간(일). 세트·횟수를 기록 기준으로 올릴지 볼 때도 같은 기간을 쓴다 */
    private static final int RECENT_DAYS = 7;

    /** 기록 기반 세트·횟수 상한 (잘못 입력한 값이 그대로 추천되지 않게). 맨몸 운동에만 적용 */
    private static final int MAX_SETS = 6;
    private static final int MAX_REPS = 30;
    private static final String CAT_BODYWEIGHT = "맨몸";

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
        // 오늘 체성분을 기록해야 추천 (오늘 몸 상태 기준으로 식단·운동을 만들기 위해). bodies는 최신순이라 0번이 가장 최근 기록
        if (!LocalDate.now().equals(bodies.get(0).inputDate))
            throw new IllegalStateException("오늘 체성분을 먼저 입력해 주세요");

        // 목표 칼로리: DailyService와 같은 계산(기초대사량 × 활동계수, 목표별 가감)을 그대로 사용
        Integer target = daily.view(memberId).kcalTarget;
        if (target == null) throw new IllegalStateException("기초대사량이 있는 체성분 기록이 필요해요");

        ProfileDto p = data.profile(memberId);
        boolean excludeDietDrug = avoidDietDrugFoods(m);
        List<String> avoidFoods = data.avoidFoods(memberId);           // AI 코치 화면에서 저장한 못 먹는 음식
        List<String> avoidExercises = data.avoidExercises(memberId);   // 못 하는 운동

        GoalDto goal = data.goal(memberId);
        String place = data.exercisePlace(memberId);            // AI 코치 화면에서 고른 운동 장소 (집/야외/헬스장, 기본 모두)
        double weightRatio = weightRatio(goal);                 // 목표별 웨이트 비중 (체중 감량 0.3 / 탄탄한 몸 0.7)

        // 목표별 식단 방향: 체중 감량 = 저칼로리, 탄탄한 몸 = 고단백 (+ 하루 단백질 목표 g)
        String foodFocus = goal == null ? null
            : RecordService.GOAL_LOSS.equals(goal.goalType) ? FOCUS_LOW_KCAL
            : RecordService.GOAL_FIRM.equals(goal.goalType) ? FOCUS_HIGH_PROTEIN : null;
        Double weightKg = bodies.get(0).weight;
        Integer proteinTarget = FOCUS_HIGH_PROTEIN.equals(foodFocus) && weightKg != null
            ? (int) Math.round(weightKg * PROTEIN_G_PER_KG) : null;

        MealPick pick = pickFoods(excludeDietDrug, avoidFoods, target, foodFocus);   // 끼니별(아침·점심·저녁·간식) 후보
        List<Map<String, Object>> foodList = pick.foods();
        List<ExerciseDb> allExercises = new ArrayList<>(exercises.findAll());
        List<ExerciseDb> exerciseList = pickExercises(allExercises, avoidExercises, place);   // 유산소·근력·맨몸 (스트레칭 제외, 고른 장소에서 할 수 있는 것만)
        List<ExerciseDb> stretchList = pickStretching(allExercises, avoidExercises, place);

        AiRecommendDto res = ai.recommend(buildRequest(m, goal, bodies.get(0), p, target, pick.targets(),
                foodList, toExerciseMaps(exerciseList),
                recentMeals(memberId), recentExercises(memberId), MIN_TOTAL_MINUTES, focusLabel(weightRatio),
                foodFocus, proteinTarget));
        verifyAndFill(res, foodList, pick.idsByMeal(), exerciseList, excludeDietDrug);
        if (!isDietOnly(p)) {   // 코칭 범위가 '식단만'이면 운동은 건드리지 않음
            Set<String> weightParts = fitExercises(res, exerciseList, cardioMinutes(goal, MIN_TOTAL_MINUTES), latestLogs(memberId));
            addStretching(res, stretchList, weightParts);   // 스트레칭은 맨 위에, 운동 시간에는 포함하지 않음
        }
        return res;
    }

    /** 다이어트약을 지금 쓰는 회원이면 true → 피해야 할 음식은 후보에서 뺀다 (중단·다른 약·약 없음은 전체 음식) */
    private static boolean avoidDietDrugFoods(MemberDto m) {
        boolean dietDrug = "DIET_DRUG".equals(m.medicationType) || "OBESITY".equals(m.medicationType);
        return dietDrug && "USING".equals(m.medicationStatus);
    }

    /** AI 서버로 보낼 JSON (키 이름은 FastAPI 쪽 RecommendRequest와 같게) */
    private Map<String, Object> buildRequest(MemberDto m, GoalDto g, BodyCompDto b, ProfileDto p, int target,
                                             Map<String, Integer> mealTargets,
                                             List<Map<String, Object>> foodList,
                                             List<Map<String, Object>> exerciseList,
                                             List<Map<String, Object>> recentMeals,
                                             List<Map<String, Object>> recentExercises,
                                             int exerciseMinutes, String exerciseFocus,
                                             String foodFocus, Integer proteinTarget) {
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
        if (foodFocus != null) req.put("food_focus", foodFocus);               // 저칼로리 / 고단백 (AI 서버 프롬프트가 읽음)
        if (proteinTarget != null) req.put("protein_target_g", proteinTarget); // 탄탄한 몸: 하루 단백질 목표(g). AI 서버가 합계를 검사
        req.put("meal_targets", mealTargets);   // 끼니별 목표 칼로리 {"아침":.., "점심":.., "저녁":.., "간식":..} (25/35/30/10%). AI 서버가 끼니별 ±30%로 검사
        req.put("summary_max_chars", 30);   // 11/18 홈 코치 한마디 길이: summary는 공백 포함 30자 이내 한 문장 (AI 서버 프롬프트에서 읽어야 적용됨)
        if (!isDietOnly(p)) {
            req.put("exercise_total_minutes", exerciseMinutes);   // 하루 운동 합계 최소값 (스트레칭 제외): 60분 이상 (스프링이 120분 안으로 맞춤)
            req.put("min_exercises", MIN_EXERCISES);              // 3가지 이상
            req.put("exercise_focus", exerciseFocus);             // 유산소 위주 / 웨이트 위주 / 균형 (llm_service 프롬프트가 읽음)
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
        if (t.equals("체중 감량")) return "감량";
        // 11/19 탄탄한 몸 = 체중은 그대로, 체지방률만 낮춤 → "유지" (예전 벌크업 "증량"은 없어짐)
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

    /** 끼니별 후보 결과: foods = AI에게 보낼 음식(중복 없음, 각 음식에 meal_types 포함), idsByMeal = 끼니별 후보 id, targets = 끼니별 목표 칼로리 */
    private record MealPick(List<Map<String, Object>> foods, Map<String, Set<Long>> idsByMeal, Map<String, Integer> targets) {}

    /**
     * 후보 음식 고르기 (끼니별). 끼니마다 food_db.meal_types에 그 끼니가 있는 음식만 따로 뽑는다.
     * 약 복용자면 avoid_for_diet_drug=0(괜찮음)인 음식만 쓴다. 1(금지)과 NULL(모름)은 DB에서부터 뺀다.
     * 매번 섞어서 고르고, 한 끼니 안에서 분류별로 개수를 제한해 한 분류로 쏠리지 않게 한다.
     * 한 음식이 여러 끼니 후보에 뽑히면 AI에게는 한 번만 보내고, 그 음식의 meal_types에 뽑힌 끼니를 모두 적는다.
     */
    private MealPick pickFoods(boolean excludeDietDrug, List<String> avoid, int target, String foodFocus) {
        List<FoodDb> all = new ArrayList<>(excludeDietDrug ? foods.findByAvoidForDietDrugFalse() : foods.findAll());

        Map<String, Integer> targets = new LinkedHashMap<>();
        Map<String, Set<Long>> idsByMeal = new LinkedHashMap<>();
        Map<Long, Map<String, Object>> union = new LinkedHashMap<>();   // food_id → AI에게 보낼 음식 정보
        Map<Long, List<String>> mealsOf = new HashMap<>();              // food_id → 이 음식이 후보로 뽑힌 끼니들

        for (int i = 0; i < MEAL_KO.length; i++) {
            String ko = MEAL_KO[i];
            int mealTarget = (int) Math.round(target * MEAL_RATIO[i]);
            targets.put(ko, mealTarget);
            int maxKcal = Math.min(MAX_FOOD_KCAL, (int) Math.round(mealTarget * MEAL_FOOD_MAX_RATIO));

            List<FoodDb> pool = new ArrayList<>(all);
            Collections.shuffle(pool);
            // 목표에 맞는 음식을 앞으로 (정렬은 안정 정렬이라 같은 그룹 안에서는 섞인 순서 유지 → 매번 다른 추천).
            // 맞는 음식이 모자라면 나머지가 뒤에서 채워서 '후보 부족' 오류가 나지 않음
            if (foodFocus != null) pool.sort(Comparator.comparing((FoodDb f) -> !fitsFocus(f, foodFocus)));
            Set<Long> ids = new LinkedHashSet<>();
            Map<String, Integer> perCategory = new HashMap<>();
            for (FoodDb f : pool) {
                if (ids.size() >= FOODS_PER_MEAL[i]) break;
                if (!hasMealType(f, MEAL_CODE[i])) continue;
                if (EXCLUDE_FOOD_CATEGORIES.contains(f.getFoodCategory())) continue;
                if (containsAny(f.getFoodName(), avoid)) continue;

                BigDecimal portion = portionOf(f);
                int kcal = kcalOf(f, portion);
                if (kcal < MIN_FOOD_KCAL || kcal > maxKcal) continue;

                int n = perCategory.getOrDefault(f.getFoodCategory(), 0);
                if (n >= FOODS_PER_CATEGORY_PER_MEAL) continue;
                perCategory.put(f.getFoodCategory(), n + 1);

                long id = f.getFoodId().longValue();
                ids.add(id);
                union.computeIfAbsent(id, k -> foodMap(f, portion, kcal));
                mealsOf.computeIfAbsent(id, k -> new ArrayList<>()).add(ko);
            }
            if (ids.size() < MIN_FOODS_PER_MEAL)
                throw new IllegalStateException("추천에 쓸 " + ko + " 음식 데이터가 부족해요");
            idsByMeal.put(ko, ids);
        }
        for (Map.Entry<Long, Map<String, Object>> e : union.entrySet())
            e.getValue().put("meal_types", mealsOf.get(e.getKey()));   // 예: ["아침","간식"] → AI는 이 끼니에만 이 음식을 쓸 수 있음
        return new MealPick(new ArrayList<>(union.values()), idsByMeal, targets);
    }

    /** 목표 방향에 맞는 음식인지. 저칼로리 = 1g당 열량이 낮음, 고단백 = 열량 중 단백질 비율이 높음 (1인분 기준) */
    private static boolean fitsFocus(FoodDb f, String focus) {
        BigDecimal portion = portionOf(f);
        int kcal = kcalOf(f, portion);
        if (kcal <= 0) return false;
        if (FOCUS_LOW_KCAL.equals(focus)) {
            double g = portion.doubleValue();
            return g > 0 && kcal / g <= LOW_DENSITY_KCAL_PER_G;
        }
        if (FOCUS_HIGH_PROTEIN.equals(focus)) {
            double protein = nutrient(f.getProtein(), portion, f.getServingSizeG());
            return protein * 4 / kcal >= HIGH_PROTEIN_RATIO;
        }
        return false;
    }

    /** food_db.meal_types("BREAKFAST,LUNCH,SNACK")에 그 끼니 코드가 있는지. 비어 있거나 NULL이면 어느 끼니에도 추천하지 않음 */
    private static boolean hasMealType(FoodDb f, String code) {
        String t = f.getMealTypes();
        if (t == null || t.isBlank()) return false;
        for (String s : t.split("[,，]")) {
            if (code.equals(s.trim())) return true;
        }
        return false;
    }

    /** 끼니 이름(아침·점심·저녁·간식) → food_db.meal_types 코드. 모르는 이름이면 null */
    private static String mealCode(String ko) {
        for (int i = 0; i < MEAL_KO.length; i++) {
            if (MEAL_KO[i].equals(ko)) return MEAL_CODE[i];
        }
        return null;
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

    /** AI에게 보낼 후보 운동 (스트레칭은 스프링이 따로 넣으므로 제외) */
    private List<ExerciseDb> pickExercises(List<ExerciseDb> allExercises, List<String> avoid, String place) {
        List<ExerciseDb> all = new ArrayList<>(allExercises);
        Collections.shuffle(all);

        List<ExerciseDb> picked = new ArrayList<>();
        Map<String, Integer> perCategory = new HashMap<>();
        for (ExerciseDb e : all) {
            if (picked.size() >= MAX_EXERCISES) break;
            if (CAT_STRETCH.equals(e.getCategory())) continue;
            if (containsAny(e.getExerciseName(), avoid)) continue;
            if (!atPlace(e, place)) continue;
            int n = perCategory.getOrDefault(e.getCategory(), 0);
            if (n >= EXERCISES_PER_CATEGORY) continue;
            perCategory.put(e.getCategory(), n + 1);
            picked.add(e);
        }
        if (picked.isEmpty()) throw new IllegalStateException("고른 장소(" + place + ")에서 추천할 운동이 없어요. 장소나 못 하는 운동을 바꿔 보세요");
        return picked;
    }

    /** 운동 장소 필터. place가 비었거나 "모두"면 전부 통과. exercise_db.place는 "집,헬스장,야외"처럼 쉼표로 이어진 글자 */
    private static boolean atPlace(ExerciseDb e, String place) {
        if (place == null || place.isBlank() || PLACE_ALL.equals(place)) return true;
        String p = e.getPlace();
        if (p == null || p.isBlank()) return true;   // 장소 정보가 없는 운동은 어디서나 할 수 있는 것으로 봄
        for (String s : p.split("[,，]")) {
            if (place.equals(s.trim())) return true;
        }
        return false;
    }

    /** 스트레칭 후보 (못 하는 운동·고른 장소에서 못 하는 것은 뺌) */
    private List<ExerciseDb> pickStretching(List<ExerciseDb> allExercises, List<String> avoid, String place) {
        List<ExerciseDb> out = new ArrayList<>();
        for (ExerciseDb e : allExercises) {
            if (CAT_STRETCH.equals(e.getCategory()) && !containsAny(e.getExerciseName(), avoid) && atPlace(e, place)) out.add(e);
        }
        Collections.shuffle(out);
        return out;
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
     * 2) 끼니 구성(아침·점심·저녁·간식 한 번씩)과, 각 음식이 그 끼니 후보·DB 끼니 태그(meal_types)에 맞는지 확인
     *    약 복용자면 추천 음식이 금지 음식이 아닌지 DB에서 한 번 더 확인
     * 3) 화면에 보여 줄 음식·운동 이름, 끼니 칼로리, 영상 URL 채우기
     */
    private void verifyAndFill(AiRecommendDto res, List<Map<String, Object>> foodList,
                               Map<String, Set<Long>> idsByMeal,
                               List<ExerciseDb> exerciseList, boolean excludeDietDrug) {
        Map<Long, String> names = new HashMap<>();
        Map<Long, Integer> kcals = new HashMap<>();
        for (Map<String, Object> f : foodList) {
            long id = ((Number) f.get("food_id")).longValue();
            names.put(id, (String) f.get("name"));
            kcals.put(id, ((Number) f.get("kcal")).intValue());
        }

        // 끼니는 아침·점심·저녁·간식이 한 번씩 (AI 서버도 확인하지만 스프링에서 한 번 더)
        List<String> types = new ArrayList<>();
        for (AiRecommendDto.Meal meal : res.meals) types.add(meal.type);
        if (types.size() != MEAL_KO.length || !types.containsAll(List.of(MEAL_KO)))
            throw new AiServerException("추천 끼니가 아침·점심·저녁·간식 한 번씩이 아니에요 (" + types + ")");

        Set<Integer> usedFoodIds = new HashSet<>();
        Map<Long, Set<String>> usedIn = new HashMap<>();   // food_id → 쓰인 끼니 이름들
        for (AiRecommendDto.Meal meal : res.meals) {
            int sum = 0;
            Set<Long> allowed = idsByMeal.get(meal.type);
            for (Long id : meal.foodIds) {
                String name = names.get(id);
                if (name == null) throw new AiServerException("추천에 후보에 없는 음식이 들어 있어요 (food_id=" + id + ")");
                if (allowed == null || !allowed.contains(id))
                    throw new AiServerException("추천 음식이 그 끼니 후보가 아니에요 (" + meal.type + ", " + name + ")");
                usedIn.computeIfAbsent(id, k -> new HashSet<>()).add(meal.type);
                meal.foodNames.add(name);
                sum += kcals.get(id);
                usedFoodIds.add(id.intValue());
            }
            meal.kcal = sum;
        }

        // 하루 총 권장 섭취량 = 추천한 끼니 칼로리를 다 더한 값 (AI 값 대신 후보 음식 칼로리로 직접 계산)
        res.totalKcal = res.meals.stream().mapToInt(x -> x.kcal == null ? 0 : x.kcal).sum();

        if (!usedFoodIds.isEmpty()) {
            for (FoodDb f : foods.findAllById(usedFoodIds)) {
                if (excludeDietDrug && !Boolean.FALSE.equals(f.getAvoidForDietDrug())) {   // 0만 통과, 1(금지)·NULL(모름)은 막음
                    throw new AiServerException("약 복용 중 피해야 하거나 확인되지 않은 음식이 추천에 들어 있어요 (" + f.getFoodName() + ")");
                }
                // DB 끼니 태그로 마지막 확인 (예: 비빔밥이 아침에 들어가면 막음)
                for (String ko : usedIn.getOrDefault(f.getFoodId().longValue(), Set.of())) {
                    String code = mealCode(ko);
                    if (code == null || !hasMealType(f, code))
                        throw new AiServerException("그 끼니에 맞지 않는 음식이 추천에 들어 있어요 (" + ko + ", " + f.getFoodName() + ")");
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

    // ───────────── 하루 운동 시간 · 유산소/웨이트 비율 · 스트레칭 ─────────────

    private static boolean isDietOnly(ProfileDto p) {
        return p != null && "DIET".equals(p.coachingScope);
    }

    /** 목표별 웨이트 비중: 체중 감량 30%(유산소 위주) · 탄탄한 몸 70%(웨이트 위주) · 그 밖 50% */
    private static double weightRatio(GoalDto g) {
        String t = g == null ? null : g.goalType;
        if (RecordService.GOAL_LOSS.equals(t)) return 0.3;
        if (RecordService.GOAL_FIRM.equals(t)) return 0.7;
        return 0.5;
    }

    /** AI 서버 프롬프트(exercise_focus)에 보낼 말 */
    private static String focusLabel(double weightRatio) {
        if (weightRatio < 0.5) return "유산소 위주";
        if (weightRatio > 0.5) return "웨이트 위주";
        return "유산소·웨이트 균형";
    }

    private static boolean isWeight(ExerciseDb e) {
        return e.getCategory() != null && CAT_WEIGHT.contains(e.getCategory());
    }

    /** 목표별 유산소 시간(분, 5분 단위): 체중 감량 = 하루의 2/3 (60분이면 40분), 탄탄한 몸 = 1/3 (20분), 그 밖 = 절반 */
    private static int cardioMinutes(GoalDto g, int total) {
        String t = g == null ? null : g.goalType;
        double share = RecordService.GOAL_LOSS.equals(t) ? CARDIO_SHARE_LOSS
                     : RecordService.GOAL_FIRM.equals(t) ? CARDIO_SHARE_FIRM : CARDIO_SHARE_OTHER;
        return Math.max(5, (int) Math.round(total * share / 5.0) * 5);
    }

    /**
     * 운동 추천을 '합계 60분 이상 ~ 120분 이하(스트레칭 제외)'로 맞춘다. AI는 어떤 운동을 고를지(순서·이유)만 쓰고, 시간은 여기서 다시 정한다.
     * 1) 웨이트(근력·맨몸): 웨이트 시간이 (60 - cardioMin)분 이상이 될 때까지 한 종목 default_minutes(기록이 더 많으면 기록 기준)로 채운다
     *    (한 부위는 3종목까지). AI가 고른 것을 먼저 쓰고 모자라면 후보에서 더함. 합계가 120분을 넘는 종목은 넣지 않는다
     * 2) 유산소는 딱 1개: AI가 먼저 고른 유산소(없으면 후보 중 첫 번째). 시간은 cardioMin분 이상이고,
     *    웨이트가 모자라면 (60 - 웨이트 시간)분으로 늘려 합계가 60분 아래로 내려가지 않게 한다 (120분 상한)
     * 순서는 웨이트 → 유산소. 오늘 웨이트로 쓴 부위 목록을 돌려준다 (같은 부위 스트레칭을 고르려고)
     */
    private Set<String> fitExercises(AiRecommendDto res, List<ExerciseDb> candidates, int cardioMin,
                                     Map<String, ExerciseLog> latest) {
        Map<Long, ExerciseDb> byId = new HashMap<>();
        for (ExerciseDb e : candidates) byId.put(e.getExerciseId().longValue(), e);

        // AI가 고른 운동을 웨이트·유산소로 나눈다 (순서 유지, 같은 운동은 한 번만)
        List<ExerciseDb> weightPool = new ArrayList<>();
        List<ExerciseDb> cardioPool = new ArrayList<>();
        Map<Long, String> reasons = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        for (AiRecommendDto.Exercise ex : res.exercises) {
            ExerciseDb e = byId.get(ex.exerciseId);
            if (e == null || !seen.add(ex.exerciseId)) continue;
            reasons.put(ex.exerciseId, ex.reason);
            (isWeight(e) ? weightPool : cardioPool).add(e);
        }
        // AI가 고르지 않은 후보는 뒤에 붙여 둔다 (시간이 모자랄 때 채우는 용)
        for (ExerciseDb e : candidates) {
            if (seen.add(e.getExerciseId().longValue())) (isWeight(e) ? weightPool : cardioPool).add(e);
        }

        // 유산소 후보가 없으면(장소 제한 등) 웨이트가 전체 시간을 채운다
        int weightMin = cardioPool.isEmpty() ? MIN_TOTAL_MINUTES : Math.max(0, MIN_TOTAL_MINUTES - cardioMin);   // 웨이트 최소 시간
        int weightCap = cardioPool.isEmpty() ? MAX_TOTAL_MINUTES : Math.max(0, MAX_TOTAL_MINUTES - cardioMin);   // 웨이트 최대 시간

        // 1) 웨이트: 최소 시간을 채우면 멈춘다 (그래서 합계는 보통 60분대, 최대 120분)
        int maxPerPart = 3;
        Map<String, Integer> perPart = new HashMap<>();
        List<AiRecommendDto.Exercise> weightOut = new ArrayList<>();
        int weightUsed = 0;
        for (ExerciseDb e : weightPool) {
            if (weightUsed >= weightMin) break;   // 60분 기준을 채웠으면 더 넣지 않음
            String part = e.getBodyPart() == null ? "기타" : e.getBodyPart();
            if (perPart.getOrDefault(part, 0) >= maxPerPart) continue;
            // 내 기록이 DB보다 많으면 기록 기준(시간도 같이 늘어남). 상한(120분)을 넘으면 DB 기본값으로 다시 시도
            Plan plan = progressedPlan(e, latest);
            if (plan == null || weightUsed + plan.minutes() > weightCap) plan = basePlan(e);
            if (weightUsed + plan.minutes() > weightCap) continue;
            perPart.merge(part, 1, Integer::sum);
            weightUsed += plan.minutes();
            AiRecommendDto.Exercise ex = exerciseOf(e, plan.minutes(), reasonOf(reasons, e), false);
            ex.sets = plan.sets();
            ex.reps = plan.reps();
            ex.fromLog = plan.fromLog();
            weightOut.add(ex);
        }

        // 2) 유산소 1개: cardioMin분 이상. 웨이트가 모자라 합계가 60분 아래면 그만큼 늘리되 합계 120분을 넘기지 않음
        List<AiRecommendDto.Exercise> cardioOut = new ArrayList<>();
        if (!cardioPool.isEmpty()) {
            ExerciseDb c = cardioPool.get(0);
            int cardioTime = Math.max(cardioMin, MIN_TOTAL_MINUTES - weightUsed);
            cardioTime = Math.max(5, Math.min(cardioTime, MAX_TOTAL_MINUTES - weightUsed));
            cardioOut.add(exerciseOf(c, cardioTime, reasonOf(reasons, c), false));
        }

        if (weightOut.isEmpty() && cardioOut.isEmpty()) return new HashSet<>();   // 후보가 없으면 AI 응답을 그대로 둠
        res.exercises.clear();
        res.exercises.addAll(weightOut);
        res.exercises.addAll(cardioOut);
        return new HashSet<>(perPart.keySet());
    }

    /** 스트레칭을 맨 위에 넣는다 (오늘 웨이트로 쓴 부위와 같은 부위 우선). 운동 시간 합계에는 들어가지 않는다 */
    private void addStretching(AiRecommendDto res, List<ExerciseDb> stretches, Set<String> weightParts) {
        List<ExerciseDb> sorted = new ArrayList<>(stretches);
        sorted.sort(Comparator.comparing((ExerciseDb s) -> !weightParts.contains(s.getBodyPart())));   // 같은 부위가 앞으로 (나머지는 섞인 순서 유지)
        List<AiRecommendDto.Exercise> out = new ArrayList<>();
        for (ExerciseDb s : sorted) {
            if (out.size() >= STRETCH_COUNT) break;
            out.add(exerciseOf(s, RecordService.defaultMinutes(s), "운동 전에 몸을 풀어 줘요", true));
        }
        res.exercises.addAll(0, out);
    }

    // ───────────── 세트·횟수 (DB 기본값 / 내 최근 기록) ─────────────

    /** 웨이트 1종목의 세트·횟수·시간. 세트×횟수 운동이 아니면 sets·reps는 null */
    private record Plan(Integer sets, Integer reps, int minutes, boolean fromLog) {}

    /** DB 기본값 그대로 */
    private static Plan basePlan(ExerciseDb e) {
        int m = RecordService.defaultMinutes(e);
        if (!hasSetsReps(e)) return new Plan(null, null, m, false);
        return new Plan(e.getDefaultSets().intValue(), e.getDefaultReps().intValue(), m, false);
    }

    /**
     * 내 최근 기록이 DB 기본값보다 많으면 그 값(상한 적용)으로 만든 계획, 아니면 null.
     * 맨몸 운동만 (기구 운동은 무게가 기록에 없어서 횟수만으로 강도를 알 수 없음).
     * 세트와 횟수를 따로 max 하지 않고, 총량(세트×횟수)이 DB보다 클 때만 기록의 세트·횟수를 통째로 쓴다.
     * 시간은 RecordService.saveExercises와 같은 공식: 기본 시간 × (세트×횟수) ÷ (기본 세트×기본 횟수)
     */
    private static Plan progressedPlan(ExerciseDb e, Map<String, ExerciseLog> latest) {
        if (!CAT_BODYWEIGHT.equals(e.getCategory()) || !hasSetsReps(e)) return null;
        ExerciseLog l = latest.get("id:" + e.getExerciseId());
        if (l == null) l = latest.get("name:" + e.getExerciseName());
        if (l == null || l.getSets() == null || l.getReps() == null) return null;

        int sets = Math.min(l.getSets(), MAX_SETS);
        int reps = Math.min(l.getReps(), MAX_REPS);
        int ds = e.getDefaultSets(), dr = e.getDefaultReps();
        if (sets < 1 || reps < 1 || sets * reps <= ds * dr) return null;

        int minutes = Math.max(1, (int) Math.round(RecordService.defaultMinutes(e) * (double) (sets * reps) / (ds * dr)));
        return new Plan(sets, reps, minutes, true);
    }

    private static boolean hasSetsReps(ExerciseDb e) {
        return e.getDefaultSets() != null && e.getDefaultSets() > 0 && e.getDefaultReps() != null && e.getDefaultReps() > 0;
    }

    /** 최근 7일 운동 기록 중 운동별 가장 최근 1건. 키: "id:운동번호"(운동이 지워졌으면 "name:이름") */
    private Map<String, ExerciseLog> latestLogs(String memberId) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(RECENT_DAYS - 1);
        List<ExerciseLog> logs = new ArrayList<>(
            exerciseLogs.findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(memberId, from, to));
        logs.sort(Comparator.comparing(ExerciseLog::getLogDate).thenComparing(ExerciseLog::getLogId));   // 같은 날이면 나중에 저장한 것이 뒤
        Map<String, ExerciseLog> out = new HashMap<>();
        for (ExerciseLog l : logs) {   // 뒤의 것이 앞의 것을 덮어씀 → 가장 최근 1건
            if (l.getExercise() != null) out.put("id:" + l.getExercise().getExerciseId(), l);
            else out.put("name:" + l.getExerciseName(), l);
        }
        return out;
    }

    private static AiRecommendDto.Exercise exerciseOf(ExerciseDb e, int minutes, String reason, boolean stretch) {
        AiRecommendDto.Exercise ex = new AiRecommendDto.Exercise();
        ex.exerciseId = e.getExerciseId().longValue();
        ex.exerciseName = e.getExerciseName();
        ex.videoUrl = e.getVideoUrl();
        ex.minutes = minutes;
        ex.reason = reason;
        ex.stretch = stretch;
        return ex;
    }

    /** AI가 쓴 이유가 있으면 그것, 없으면(스프링이 더한 운동) 기본 문장 */
    private static String reasonOf(Map<Long, String> reasons, ExerciseDb e) {
        String r = reasons.get(e.getExerciseId().longValue());
        return r == null || r.isBlank() ? "목표에 맞춰 시간을 채우기 위해 더했어요" : r;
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