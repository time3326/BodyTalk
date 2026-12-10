package com.smhrd.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 식단·운동 추천 (스프링 → AI 서버).
 * 스프링이 하는 일: 회원·목표·체성분·목표 칼로리·최근 7일 식단/운동 기록 모으기,
 *                  DB에서 후보 운동 고르기, 음식은 끼니별(아침·점심·저녁·간식)로 5개씩 '한 끼 조합'을 미리 만들기
 *                  (목표 태그 rec_goal·끼니 태그 meal_types·약 복용자 금지 음식 제외, 끼니 목표 칼로리에 맞는 조합만),
 *                  AI 응답이 후보 안에서만 나왔는지 확인하고 이름·칼로리 채우기
 *   (12/01) 추천 후보는 목표 태그(rec_goal)가 있는 음식만. 후보가 모자라도 태그 없는 음식을 끌어오지 않음 (오징어회·설렁탕 같은 음식이 섞이던 문제)
 *   (12/01) 같은 음식이 여러 끼니에 나와도 됨 (예: 점심·저녁 모두 현미밥). rec_goal 후보가 52개라 '하루 한 번' 제한이 있으면 저녁 조합이 안 만들어짐
 *   (12/01) 아침·점심·저녁은 반찬 1개 이상. 한 조합 안에 닭가슴살 종류·잎채소는 하나씩만
 *   칼로리가 끼니 목표에 안 맞으면 간식을 빼고 3끼(30/40/30%)로 다시 만듦
 *   (12/01) 하루 1끼=점심만, 2끼=점심·저녁(45/55%). 한 끼는 MAX_MEAL_KCAL(900kcal) 안팎이라 하루 목표보다 적게 추천될 수 있음
 *           1끼는 기초대사량보다 낮아도 추천(화면에 안내 문구). 2끼는 합계가 기초대사량보다 낮으면 간식을 더함
 * AI 서버가 하는 일: 끼니마다 조합 5개 중 1개를 고르고, 운동을 구성하고, 이유 설명 (음식을 직접 섞지 않음)
 * 개인정보 최소화: 아이디·닉네임·복용 약 정보는 AI 서버로 보내지 않는다.
 */
@Service
public class RecommendService {

    // ---- 후보 고르는 기준 (필요하면 숫자만 바꾸면 됨) ----
    // 끼니 4개: 화면·AI에 쓰는 이름 / food_db.meal_types·meal_log에 쓰는 코드 / 하루 칼로리 중 차지하는 비율 (합 100%)
    private static final String[] MEAL_KO = {"아침", "점심", "저녁", "간식"};
    private static final String[] MEAL_CODE = {"BREAKFAST", "LUNCH", "DINNER", "SNACK"};
    private static final double[] MEAL_RATIO = {0.25, 0.35, 0.30, 0.10};
    private static final double[] MEAL_RATIO_NO_SNACK = {0.30, 0.40, 0.30};   // 간식을 뺄 때 (아침·점심·저녁만, 합 100%)
    // 12/01 하루 1끼·2끼 먹는 회원 (profile.daily_meal_count): 끼니 이름 순서(MEAL_KO)에서 몇 번째 끼니를 쓸지 + 비율
    private static final int[] IDX_ALL = {0, 1, 2, 3};          // 아침·점심·저녁·간식
    private static final int[] IDX_NO_SNACK = {0, 1, 2};        // 아침·점심·저녁
    private static final int[] IDX_TWO = {1, 2};                // 2끼 = 점심·저녁
    private static final double[] RATIO_TWO = {0.45, 0.55};
    private static final int[] IDX_ONE = {1};                   // 1끼 = 점심
    private static final double[] RATIO_ONE = {1.0};
    private static final int MAX_MEAL_KCAL = 900;               // 1끼·2끼일 때 한 끼 목표 칼로리 상한. 하루 목표를 다 채우지 못해도 이보다 큰 한 끼는 추천하지 않음 (태그 음식만으로 안정적으로 조합이 나오는 한계가 약 900kcal. 1000kcal는 약 복용자에서 조합이 안 나옴)
    private static final int MIN_SNACK_KCAL = 150;              // 2끼에 간식을 더할 때 간식 목표의 최소·최대
    private static final int MAX_SNACK_KCAL = 400;
    private static final int[] IDX_TWO_SNACK = {1, 2, 3};       // 2끼 + 간식
    private static final int MIN_SIDE_DISHES = 1;            // 아침·점심·저녁 한 끼 조합의 반찬 최소 개수 (12/01: 2 → 1) (반찬 = 고기·생선·계란·두부 반찬 + 채소·나물·김치·해조류. 국·과일·유제품은 제외)
    private static final Set<String> NOT_SIDE_CATEGORIES = Set.of("유제품", "단백질보충식품");   // 단백질 역할이어도 반찬으로는 세지 않는 분류
    private static final String[] MEAL_PREFIX = {"B", "L", "D", "S"};   // 조합 id 앞글자 (B1 = 아침 1번 조합, L2 = 점심 2번 조합 ...)
    private static final int COMBOS_PER_MEAL = 5;            // 끼니마다 AI에게 보낼 한 끼 조합 수
    private static final int MIN_COMBOS_PER_MEAL = 3;        // 한 끼니 조합이 이보다 적으면 추천하지 않음
    private static final int COMBO_TRIES = 3000;             // 조합을 무작위로 만들어 보는 횟수 (끼니·조건 단계마다). ±10%로 좁아져서 넉넉히 시도
    /** 조합 칼로리가 끼니 목표에서 벗어나도 되는 비율: ±10% 한 단계만 쓴다 (넓히지 않음).
     *  어떤 조합을 골라도 하루 합계가 목표의 ±10% 근처에 들어온다. AI 서버의 끼니별 검사(llm_service.py MEAL_KCAL_TOLERANCE)와 같은 값 */
    // 12/01: 조합이 모자라면 허용 폭을 단계적으로 넓힌다 (처음엔 ±10%로 엄격하게, 5개가 안 나오면 ±15% → ±20% → ±30%).
    //        그래도 3개가 안 되면 buildCombos에서 단백질 하한을 풀어 본다. 목표 태그 없는 음식은 끝까지 쓰지 않음. ("음식 데이터가 부족해요" 방지)
    private static final double[] COMBO_KCAL_TOLERANCES = {0.10, 0.15, 0.20, 0.30};
    private static final int COMBO_MIN_SLACK = 15;           // 간식처럼 목표가 작은 끼니는 최소 이만큼(kcal)은 허용 (AI 서버 MEAL_KCAL_MIN_SLACK과 같은 값)
    private static final double COMBO_PROTEIN_MIN_RATIO = 0.8;   // 탄탄한 몸: 조합 단백질 >= 끼니 비율 × 하루 단백질 목표 × 이 값 (그러면 어떤 조합을 골라도 하루 합이 목표의 80% 이상)
    private static final int MAX_FOOD_KCAL = 800;            // 1인분 칼로리가 이보다 크면 후보에서 뺌
    /** 식사 추천에서 뺄 음식 분류 (예: 과자, 주류). food_category 값과 똑같이 적기. 분류를 확인한 뒤 채우면 됨 */
    private static final Set<String> EXCLUDE_FOOD_CATEGORIES = Set.of();

    // ---- 목표별 식단 방향 (체중 감량 = 저칼로리 / 탄탄한 몸 = 고단백) ----
    private static final String FOCUS_LOW_KCAL = "저칼로리";
    private static final String FOCUS_HIGH_PROTEIN = "고단백";
    private static final double PROTEIN_G_PER_KG = 1.6;           // 탄탄한 몸: 하루 단백질 목표 = 체중 × 1.6g

    private static final int MAX_EXERCISES = 50;
    private static final int EXERCISES_PER_CATEGORY = 20;   // 근력이 20개라 전부 후보에 들어가야 120분 웨이트 위주를 채울 수 있음

    private static final Logger log = LoggerFactory.getLogger(RecommendService.class);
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
    // 12/09 같은 요일에 자주 먹는 음식: 오늘과 같은 요일의 지난 4주 중 같은 끼니에 같은 음식을 2번 이상 먹었으면 그 끼니 조합에 우선 넣음
    private static final int FAVORITE_WEEKS = 4;
    private static final int FAVORITE_MIN_DAYS = 2;
    private static final int FAVORITE_COMBOS = COMBOS_PER_MEAL;   // 자주 먹는 음식이 든 조합을 끼니마다 최대 이 개수까지 먼저 넣음 (5개 전부 = AI가 어느 조합을 골라도 그 음식이 들어감. 모자라면 나머지는 일반 조합)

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
        // AI 코치 화면에서 저장한 못 먹는 음식·못 하는 운동(영구) + 챗봇에서 "오늘만 빼 달라"고 한 것(오늘 날짜만)
        List<String> avoidFoods = mergeNames(data.avoidFoods(memberId), data.todayAvoidFoods(memberId));
        List<String> avoidExercises = mergeNames(data.avoidExercises(memberId), data.todayAvoidExercises(memberId));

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

        Number bmrNum = bodies.get(0).bmr;                      // 기초대사량: 하루 식단 합계가 이 값 아래로 내려가지 않게 조합 단계에서 걸러냄
        Integer bmr = bmrNum == null ? null : (int) Math.round(bmrNum.doubleValue());

        MealPick pick;   // 끼니별(아침·점심·저녁·간식) 한 끼 조합 5개씩
        Map<String, Set<String>> favorites = favoriteFoods(memberId);   // 12/09 같은 요일에 자주 먹는 음식 (끼니별, 없으면 빈 값)
        List<String> foreverAvoid = data.avoidFoods(memberId);   // 영구 못 먹는 음식 (원인 안내와 재시도에 씀)
        try {
            pick = pickMeals(excludeDietDrug, avoidFoods, target, foodFocus, proteinTarget, bmr, mealCountOf(p), favorites);
        } catch (IllegalStateException e) {
            // 오늘만 제외한 음식이 쌓여서 후보가 바닥난 경우: 오늘만 목록은 풀고 영구 목록(못 먹는 음식)만 지켜서 다시 만든다
            List<String> todayOnly = data.todayAvoidFoods(memberId);
            if (todayOnly == null || todayOnly.isEmpty()) throw avoidShortage(e, foreverAvoid.size());
            log.warn("[추천] 오늘만 뺀 음식({}개)까지 빼면 조합이 부족해서, 오늘만 목록은 풀고 영구 목록만 지켜 다시 만듭니다: {}", todayOnly.size(), e.getMessage());
            try {
                pick = pickMeals(excludeDietDrug, foreverAvoid, target, foodFocus, proteinTarget, bmr, mealCountOf(p), favorites);
            } catch (IllegalStateException e2) {
                throw avoidShortage(e2, foreverAvoid.size());
            }
        }
        List<Map<String, Object>> foodList = pick.foods();
        List<ExerciseDb> allExercises = new ArrayList<>(exercises.findAll());
        List<ExerciseDb> exerciseList = pickExercises(allExercises, avoidExercises, place);   // 유산소·근력·맨몸 (스트레칭 제외, 고른 장소에서 할 수 있는 것만)
        List<ExerciseDb> stretchList = pickStretching(allExercises, place);

        // 1끼·2끼(한 끼 상한 적용)면 AI 서버에는 '하루 목표 = 끼니별 목표의 합', 단백질 목표도 같은 비율로 낮춰서 보낸다 (그래야 AI 서버 검사가 통과)
        int reqTarget = pick.reduced() ? pick.totalTarget() : target;
        Integer reqProtein = proteinTarget != null && pick.reduced() ? (Integer) (int) Math.round(proteinTarget * (reqTarget / (double) target)) : proteinTarget;
        Map<String, Object> req = buildRequest(m, goal, bodies.get(0), p, reqTarget, pick.targets(),
                pick.combos(), toExerciseMaps(exerciseList),
                recentMeals(memberId), recentExercises(memberId), MIN_TOTAL_MINUTES, focusLabel(weightRatio),
                foodFocus, reqProtein);
        applyRelaxedLimits(req, pick);
        AiRecommendDto res = ai.recommend(req);
        // 2끼인데 간식을 더해도 기초대사량을 못 채운 경우: 코치 한마디로 알려 줌 (1끼 안내는 card-body.jspf)
        verifyAndFill(res, foodList, pick.idsByMeal(), exerciseList, excludeDietDrug);
        res.proteinTargetG = reqProtein;   // 12/10 식단 영양 카드의 단백질 달성률용 (탄탄한 몸만 값이 있고, 1끼·2끼면 낮춘 목표)
        // 12/08 2끼 합계가 기초대사량보다 낮으면 코치 한마디로 알려 줌 (1끼 안내는 card-body.jspf)
        if (mealCountOf(p) == 2 && pick.relaxBmr() && bmr != null && res.totalKcal < bmr) res.summary = "기초대사량보다 적어요. 간식을 더 챙겨요";
        if (!isDietOnly(p)) {   // 코칭 범위가 '식단만'이면 운동은 건드리지 않음
            Set<String> weightParts = fitExercises(res, exerciseList, cardioMinutes(goal, MIN_TOTAL_MINUTES), latestLogs(memberId));
            addStretching(res, stretchList, weightParts);   // 스트레칭은 맨 위에, 운동 시간에는 포함하지 않음
        }
        // 코칭 범위에 맞게 안 쓰는 쪽을 비운다 → 홈 추천 카드·챗봇(today_plan)에 그쪽이 안 나옴 (식단만 = 운동 없음, 운동만 = 식단 없음)
        if (isDietOnly(p)) {
            res.exercises = new ArrayList<>();
        } else if (isExerciseOnly(p)) {
            res.meals = new ArrayList<>();
            res.totalKcal = 0;
        }
        return res;
    }

    /**
     * 이미 만들어 둔 오늘 추천(저장해 둔 것)에 스트레칭이 없으면 exercise_db에서 골라 맨 위에 넣는다.
     * 스트레칭 기능이 생기기 전에 만든 추천이나 그때 스트레칭 후보가 없어서 빠진 추천용. 이미 있으면 그대로 둠.
     * 운동이 하나도 없는 추천(식단만 코칭)에는 넣지 않는다. 추천을 저장해 둔 걸 꺼내 화면에 보내기 직전에 한 번 부르면 됨
     */
    public void ensureStretching(AiRecommendDto res, String memberId) {
        if (res == null || res.exercises == null || res.exercises.isEmpty()) return;
        if (res.exercises.stream().anyMatch(e -> e.stretch)) return;
        List<ExerciseDb> all = new ArrayList<>(exercises.findAll());
        Map<Long, ExerciseDb> byId = new HashMap<>();
        for (ExerciseDb e : all) byId.put(e.getExerciseId().longValue(), e);
        Set<String> weightParts = new HashSet<>();   // 오늘 웨이트 부위와 같은 스트레칭을 앞으로
        for (AiRecommendDto.Exercise ex : res.exercises) {
            ExerciseDb e = byId.get(ex.exerciseId);
            if (e != null && isWeight(e) && e.getBodyPart() != null) weightParts.add(e.getBodyPart());
        }
        addStretching(res, pickStretching(all, data.exercisePlace(memberId)), weightParts);
    }

    /** 다이어트약을 지금 쓰는 회원이면 true → 피해야 할 음식은 후보에서 뺀다 (중단·다른 약·약 없음은 전체 음식) */
    private static boolean avoidDietDrugFoods(MemberDto m) {
        boolean dietDrug = "DIET_DRUG".equals(m.medicationType) || "OBESITY".equals(m.medicationType);
        return dietDrug && "USING".equals(m.medicationStatus);
    }

    /** 조합을 만들 때 조건을 풀었으면 AI 서버 검사도 같은 기준으로 맞춘다 (안 그러면 AI 서버가 "범위 밖"이라며 거절함) */
    @SuppressWarnings("unchecked")
    private static void applyRelaxedLimits(Map<String, Object> req, MealPick pick) {
        if (pick.maxTol() > COMBO_KCAL_TOLERANCES[0] + 1e-9) {   // 끼니 칼로리 허용 폭을 넓힌 경우
            req.put("meal_kcal_tolerance", pick.maxTol());
            req.put("total_kcal_tolerance", pick.maxTol() + 0.05);   // 하루 합계는 끼니별 오차가 쌓일 수 있어 조금 더 여유
        }
        if (pick.proteinRelaxed()) req.remove("protein_target_g");   // 단백질 하한을 푼 끼니가 있으면 AI 서버의 단백질 합계 검사도 뺌
        if (pick.relaxBmr() && req.get("body") instanceof Map) ((Map<String, Object>) req.get("body")).remove("bmr");   // 기초대사량 하한 해제
    }

    /** AI 서버로 보낼 JSON (키 이름은 FastAPI 쪽 RecommendRequest와 같게) */
    private Map<String, Object> buildRequest(MemberDto m, GoalDto g, BodyCompDto b, ProfileDto p, int target,
                                             Map<String, Integer> mealTargets,
                                             Map<String, List<Map<String, Object>>> mealCombos,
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
        req.put("meal_targets", mealTargets);   // 끼니별 목표 칼로리 {"아침":.., "점심":.., "저녁":.., "간식":..} (25/35/30/10%). 조합은 이미 이 목표에 맞춰 만들어 보냄
        req.put("summary_max_chars", 30);   // 11/18 홈 코치 한마디 길이: summary는 공백 포함 30자 이내 한 문장 (AI 서버 프롬프트에서 읽어야 적용됨)
        if (!isDietOnly(p)) {
            req.put("exercise_total_minutes", exerciseMinutes);   // 하루 운동 합계 최소값 (스트레칭 제외): 60분 이상 (스프링이 120분 안으로 맞춤)
            req.put("min_exercises", MIN_EXERCISES);              // 3가지 이상
            req.put("exercise_focus", exerciseFocus);             // 유산소 위주 / 웨이트 위주 / 균형 (llm_service 프롬프트가 읽음)
        }
        req.put("recent_meals", recentMeals);            // 최근 7일 식단 (없으면 빈 목록)
        req.put("recent_exercises", recentExercises);    // 최근 7일 운동 (없으면 빈 목록)
        req.put("candidate_meals", mealCombos);   // 끼니별 한 끼 조합 {"아침":[{id:"B1", food_ids, items, kcal, protein_g...}, ...5개], ...}. AI는 끼니마다 id 하나만 고름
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
    public List<Map<String, Object>> recentMeals(String memberId) {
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

    /**
     * 12/09 같은 요일에 자주 먹는 음식: 오늘과 같은 요일의 지난 4주 식단 기록 중, 같은 끼니에 같은 음식을 2번 이상 먹은 것.
     * 결과: 끼니(아침·점심·저녁·간식) → 음식 이름들. 기록이 모자라면(가입 초기) 빈 값이라 일반 추천과 같다.
     * food_db에 연결되지 않은 음식(직접 입력)은 조합에 못 넣으므로 이름이 맞는 것만 쓰인다.
     * 읽다가 문제가 생겨도 추천은 계속돼야 해서 빈 값으로 돌려준다.
     */
    private Map<String, Set<String>> favoriteFoods(String memberId) {
        Map<String, Set<String>> out = new HashMap<>();
        try {
            LocalDate today = LocalDate.now();
            LocalDate from = today.minusWeeks(FAVORITE_WEEKS);
            Map<String, Map<String, Set<LocalDate>>> daysByMeal = new HashMap<>();   // 끼니 → 음식 이름 → 먹은 날짜(오늘과 같은 요일만)
            for (MealLog ml : mealLogs.findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(memberId, from, today.minusDays(1))) {
                if (ml.getLogDate() == null || ml.getLogDate().getDayOfWeek() != today.getDayOfWeek()) continue;
                String meal = mealKo(ml.getMealType());
                String food = ml.getFoodName();
                if (meal == null || food == null || food.isBlank()) continue;
                daysByMeal.computeIfAbsent(meal, k -> new HashMap<>()).computeIfAbsent(food, k -> new HashSet<>()).add(ml.getLogDate());
            }
            for (Map.Entry<String, Map<String, Set<LocalDate>>> me : daysByMeal.entrySet()) {
                for (Map.Entry<String, Set<LocalDate>> fe : me.getValue().entrySet()) {
                    if (fe.getValue().size() >= FAVORITE_MIN_DAYS) out.computeIfAbsent(me.getKey(), k -> new LinkedHashSet<>()).add(fe.getKey());
                }
            }
            if (!out.isEmpty()) log.info("[추천] 같은 요일 자주 먹는 음식: {}", out);
        } catch (RuntimeException e) {
            log.warn("[추천] 자주 먹는 음식을 못 읽어 건너뜀: {}", e.getMessage());
            out.clear();
        }
        return out;
    }

    /** meal_log.meal_type → 끼니 이름 (그 밖의 값은 null) */
    private static String mealKo(String mealType) {
        if (mealType == null) return null;
        return switch (mealType) {
            case "BREAKFAST" -> "아침";
            case "LUNCH" -> "점심";
            case "DINNER" -> "저녁";
            case "SNACK" -> "간식";
            default -> null;
        };
    }

    /** 조합 안에 자주 먹는 음식(이름이 같은 것)이 몇 개 들어 있는지 */
    private static int favoriteCount(Combo c, Set<String> favNames) {
        if (favNames == null || favNames.isEmpty()) return 0;
        int n = 0;
        for (Item it : c.items()) {
            if (favNames.contains(it.food().getFoodName())) n++;
        }
        return n;
    }

    /** 조합 안에 자주 먹는 음식이 있는지 */
    private static boolean hasFavorite(Combo c, Set<String> favNames) {
        return favoriteCount(c, favNames) > 0;
    }

    /** 최근 7일 운동: 날짜·운동 이름·분 */
    public List<Map<String, Object>> recentExercises(String memberId) {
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

    // ───────────── 한 끼 조합 만들기 ─────────────
    // 음식 하나하나를 AI에게 보내지 않고, 코드가 끼니별로 '주식 + 단백질 + 채소'처럼 한 끼 조합을 미리 만들어 보낸다.
    // AI는 끼니마다 조합 하나를 고르고 이유만 쓴다 (칼로리·단백질 계산, 어색한 조합 걸러내기는 모두 코드가 함)

    /** 목표 태그(food_db.rec_goal) 값 */
    private static final String GOAL_TAG_DIET = "DIET";
    private static final String GOAL_TAG_MUSCLE = "MUSCLE";
    private static final String GOAL_TAG_BOTH = "BOTH";

    /** 음식의 역할 = 한 끼 조합에서 들어가는 자리 */
    private enum Role {
        STAPLE,      // 주식: 밥·면·빵·떡·고구마·감자 등
        PROTEIN,     // 단백질 반찬: 고기·생선·계란·두부·유제품·단백질 보충식품 등
        VEG,         // 채소·나물·해조류·김치
        SOUP,        // 가벼운 국 (미역국·된장찌개 등)
        SOUP_MAIN,   // 단백질이 많은 국 (갈비탕·닭곰탕 등) → 주식 + 이 국 + 채소로 한 끼
        FRUIT,       // 과일
        SNACK,       // 간식 (견과·과자·음료 등)
        COMPLETE     // 한 그릇으로 끼니가 되는 음식 (비빔밥·회덮밥·초밥·닭죽·샌드위치 등). 다른 주식·국과 묶지 않음
    }

    // 분류(food_category) → 역할. 여기 없는 분류(소스/양념 등)는 조합에 쓰지 않음
    private static final Map<String, Role> ROLE_BY_CATEGORY = Map.ofEntries(
        Map.entry("밥/죽", Role.STAPLE), Map.entry("면/파스타", Role.STAPLE), Map.entry("빵", Role.STAPLE),
        Map.entry("김밥", Role.STAPLE), Map.entry("떡/떡볶이", Role.STAPLE), Map.entry("샌드위치", Role.STAPLE),
        Map.entry("피자", Role.STAPLE), Map.entry("햄버거", Role.STAPLE),
        Map.entry("닭고기", Role.PROTEIN), Map.entry("소고기", Role.PROTEIN), Map.entry("돼지고기", Role.PROTEIN),
        Map.entry("오리/양고기", Role.PROTEIN), Map.entry("고기요리", Role.PROTEIN), Map.entry("생선/해산물", Role.PROTEIN),
        Map.entry("계란", Role.PROTEIN), Map.entry("두부/콩", Role.PROTEIN), Map.entry("유제품", Role.PROTEIN),
        Map.entry("단백질보충식품", Role.PROTEIN), Map.entry("치킨", Role.PROTEIN), Map.entry("만두", Role.PROTEIN),
        Map.entry("채소", Role.VEG), Map.entry("반찬", Role.VEG), Map.entry("김치", Role.VEG),
        Map.entry("해조류", Role.VEG), Map.entry("샐러드", Role.VEG),
        Map.entry("국/찌개/탕", Role.SOUP),
        Map.entry("과일", Role.FRUIT),
        Map.entry("견과/씨앗", Role.SNACK), Map.entry("과자/간식", Role.SNACK), Map.entry("케이크/디저트", Role.SNACK),
        Map.entry("아이스크림/빙수", Role.SNACK), Map.entry("커피/음료", Role.SNACK));

    // 역할을 바꾸는 기준: 한 그릇 음식 / 전분 채소(고구마·감자·옥수수) / 단백질 많은 국
    private static final Set<String> COMPLETE_CATEGORIES = Set.of("밥/죽", "김밥", "샌드위치", "면/파스타", "샐러드", "피자", "햄버거");
    private static final int COMPLETE_MIN_KCAL = 250;            // 이 칼로리 이상이면서
    private static final double COMPLETE_MIN_PROTEIN_G = 14;     // 단백질이 이 이상이면 한 그릇 음식
    private static final double STARCHY_CARBS_G = 20;            // 채소 분류인데 탄수화물이 이 이상이면 주식 (고구마·감자·옥수수)
    private static final double SOUP_MAIN_MIN_PROTEIN_G = 15;    // 국 중에서 단백질이 이 이상이고
    private static final int SOUP_MAIN_MIN_KCAL = 150;           // 칼로리가 이 이상이면 단백질 국

    /** 다른 단백질 반찬 옆에 곁들일 수 있는 단백질 (고기·생선 하나 + 이 분류 하나, 또는 이 분류끼리 다른 분류 둘) */
    private static final Set<String> SIDE_PROTEIN_CATEGORIES = Set.of("계란", "두부/콩", "유제품", "단백질보충식품");

    /** 한 조합에 하나만 들어갈 수 있는 비슷한 음식 묶음 (12/01). 음식 이름에 이 글자가 들어 있으면 같은 묶음으로 본다.
     *  예: 닭가슴살(구운것) + 닭가슴살 스테이크, 상추 + 양상추 같은 조합 방지. 필요하면 묶음을 더 추가하면 됨 */
    private static final Map<String, List<String>> SIMILAR_FOOD_GROUPS = Map.of(
        "닭가슴살", List.of("닭가슴살"),
        "잎채소", List.of("상추", "양배추"),       // '양상추'는 '상추'를 포함해서 같이 걸림
        "고구마", List.of("고구마"));

    // 끼니별 조합 틀 (역할 순서 = 화면에 보이는 순서). 같은 틀이 여러 번 있으면 그만큼 자주 뽑힘
    // 한 그릇 음식(COMPLETE)은 국·다른 주식과 묶지 않음 (예: 회덮밥 + 육개장 같은 조합이 나오지 않게)
    private static final Role ST = Role.STAPLE, PR = Role.PROTEIN, VG = Role.VEG, SP = Role.SOUP, SM = Role.SOUP_MAIN,
                              FR = Role.FRUIT, SN = Role.SNACK, CP = Role.COMPLETE;
    // 아침·점심·저녁 틀은 모두 반찬(PR·VG) 2개 이상 (MIN_SIDE_DISHES). 한 그릇 음식(CP)도 반찬 2개를 곁들임
    private static final Role[][] TEMPLATES_BREAKFAST = {
        {ST, PR, VG}, {ST, PR, VG}, {ST, PR, PR}, {ST, PR, VG, FR}, {CP, VG, VG}, {CP, PR, VG},
        {ST, PR, PR, VG}, {CP, PR, VG, FR}, {ST, PR, PR, VG, FR}, {CP, PR, PR, VG}};   // 12/01: 목표 칼로리가 큰 사람(아침 600kcal 이상)도 조합이 나오도록 틀 추가
    private static final Role[][] TEMPLATES_MAIN = {   // 점심·저녁
        {ST, PR, VG}, {ST, PR, VG}, {ST, PR, PR, VG}, {ST, PR, VG, VG}, {ST, PR, VG, SP}, {ST, SM, VG, VG}, {CP, VG, VG}, {CP, PR, VG},
        // 12/01: 목표 칼로리가 큰 사람도 조합이 나오도록 구성 틀 추가 (음식 수를 늘려 칼로리를 채움)
        {ST, PR, PR, VG, VG}, {ST, PR, VG, VG, SP}, {ST, PR, PR, VG, SP}, {ST, SM, VG, VG, FR},
        {CP, PR, VG, VG}, {CP, PR, VG, FR}, {CP, PR, PR, VG},
        {ST, PR, PR, VG, VG, SP}, {CP, PR, PR, VG, VG}};   // 점심·저녁 한 끼가 1,000kcal 안팎으로 큰 경우용
    private static final Role[][] TEMPLATES_SNACK = {
        {SN}, {SN, SN}, {FR, SN}, {FR, PR}, {PR}, {PR, PR}, {FR}};

    /** 끼니별 후보 결과: combos = AI에게 보낼 끼니별 조합, foods = 조합에 쓰인 음식(중복 없음, 이름·칼로리 확인용),
     *  idsByMeal = 끼니별 조합에 쓰인 음식 id, targets = 끼니별 목표 칼로리 */
    private record MealPick(Map<String, List<Map<String, Object>>> combos, List<Map<String, Object>> foods,
                            Map<String, Set<Long>> idsByMeal, Map<String, Integer> targets,
                            int totalTarget,          // 끼니별 목표 칼로리의 합 (1끼·2끼면 하루 목표보다 작을 수 있음)
                            boolean reduced,          // 1끼·2끼 식단이라 한 끼 상한(MAX_MEAL_KCAL)을 적용했는지
                            boolean relaxBmr,         // 하루 합계가 기초대사량 아래가 될 수 있어 기초대사량 하한을 풀었는지 (1끼, 간식으로도 못 채운 2끼)
                            double maxTol,            // 조합을 만들 때 실제로 쓴 칼로리 허용 폭 중 가장 큰 값 (AI 서버 검사용)
                            boolean proteinRelaxed) {}   // 단백질 하한을 푼 끼니가 있는지 (AI 서버 검사용)

    /** 한 끼니의 조합 후보 + 그 조합을 만들 때 쓴 조건 */
    private record ComboResult(List<Combo> combos, double tol, boolean proteinRelaxed) {}

    /** 조합에 들어갈 음식 1개 (1인분 기준 영양 포함) */
    private record Item(FoodDb food, BigDecimal portion, int kcal, double protein, double carbs, double fat, double grams, Role role) {
        long id() { return food.getFoodId().longValue(); }
    }

    /** 한 끼 조합 (음식들의 1인분 영양 합) */
    private record Combo(List<Item> items, int kcal, double protein, double carbs, double fat, double grams) {}

    private record Scored(Combo combo, double score) {}

    /**
     * 끼니별 한 끼 조합 5개씩 만들기.
     * 쓸 수 있는 음식: food_db.meal_types에 그 끼니가 있고, 목표 태그(rec_goal)가 이 목표에 맞는 음식.
     *   약 복용자면 avoid_for_diet_drug=0(괜찮음)인 음식만 (1(금지)과 NULL(모름)은 DB에서부터 뺌). 못 먹는 음식도 뺌.
     * 조합 칼로리가 그 끼니 목표 칼로리의 ±10% 안에 드는 것만 쓴다 (간식처럼 작은 끼니는 최소 ±15kcal). 허용 폭은 넓히지 않는다.
     * 기초대사량이 있으면 조합 칼로리는 '기초대사량 × 끼니 비율' 이상이어야 한다 (그러면 하루 합계가 항상 기초대사량 이상).
     * 조합이 모자라도 목표 태그가 없는 음식은 쓰지 않는다 (12/01). 같은 음식이 여러 끼니 후보에 나와도 된다.
     * 탄탄한 몸이면 조합마다 단백질 최소량도 지킨다. 매번 무작위로 만들어서 추천이 달라진다.
     */
    private MealPick pickMeals(boolean excludeDietDrug, List<String> avoid, int target, String foodFocus, Integer proteinTarget, Integer bmr, int mealCount, Map<String, Set<String>> fav) {
        List<FoodDb> all = new ArrayList<>(excludeDietDrug ? foods.findByAvoidForDietDrugFalse() : foods.findAll());
        // 12/01 하루 1끼·2끼: 하루 목표를 억지로 채우지 않고, 한 끼를 MAX_MEAL_KCAL 이하로 만든다 (하루 합계가 목표보다 낮아질 수 있음)
        if (mealCount == 1) return buildMealPick(all, IDX_ONE, RATIO_ONE, true, avoid, target, foodFocus, proteinTarget, bmr, fav);
        if (mealCount == 2) return twoMealPick(all, avoid, target, foodFocus, proteinTarget, bmr, fav);
        // 12/08 하루 끼니 3 = 아침·점심·저녁만 (간식 없음). 4 = 3끼+간식. 값이 없으면(0) 예전처럼 간식 포함 먼저 시도
        if (mealCount == 3) return buildMealPick(all, IDX_NO_SNACK, MEAL_RATIO_NO_SNACK, false, avoid, target, foodFocus, proteinTarget, bmr, fav);
        try {
            return buildMealPick(all, IDX_ALL, MEAL_RATIO, false, avoid, target, foodFocus, proteinTarget, bmr, fav);   // 먼저 4끼(간식 포함)로
        } catch (IllegalStateException e) {
            // 끼니 칼로리에 맞는 조합이 모자라거나 칼로리가 너무 높아지면 → 간식을 빼고 3끼로 다시
            log.info("[추천] 4끼(간식 포함) 조합 실패 → 3끼로 다시: {}", e.getMessage());
            return buildMealPick(all, IDX_NO_SNACK, MEAL_RATIO_NO_SNACK, false, avoid, target, foodFocus, proteinTarget, bmr, fav);
        }
    }

    /** 2끼: 점심·저녁 합계가 기초대사량보다 낮으면 간식을 더한다. 간식 조합이 안 나오면 2끼만 추천 */
    private MealPick twoMealPick(List<FoodDb> all, List<String> avoid, int target, String foodFocus, Integer proteinTarget, Integer bmr, Map<String, Set<String>> fav) {
        int lunch = Math.min((int) Math.round(target * RATIO_TWO[0]), MAX_MEAL_KCAL);
        int dinner = Math.min((int) Math.round(target * RATIO_TWO[1]), MAX_MEAL_KCAL);
        if (bmr != null && lunch + dinner < bmr) {
            int snack = Math.max(MIN_SNACK_KCAL, Math.min(MAX_SNACK_KCAL, bmr - lunch - dinner));
            double[] ratios = {lunch / (double) target, dinner / (double) target, snack / (double) target};
            try {
                return buildMealPick(all, IDX_TWO_SNACK, ratios, true, avoid, target, foodFocus, proteinTarget, bmr, fav);
            } catch (IllegalStateException e) {
                log.info("[추천] 2끼 + 간식 조합 실패 → 2끼만: {}", e.getMessage());
            }
        }
        return buildMealPick(all, IDX_TWO, RATIO_TWO, true, avoid, target, foodFocus, proteinTarget, bmr, fav);
    }

    /** profile.daily_meal_count → 끼니 수 (1·2·3이면 그 끼니 수 로직, 4면 3끼+간식, 값이 없으면 0 = 기본 로직) */
    private static int mealCountOf(ProfileDto p) {
        Integer n = p == null ? null : p.dailyMealCount;
        return n == null ? 0 : n;
    }

    /** idxs(MEAL_KO 번호)에 해당하는 끼니들에 대해 ratios 비율로 조합을 만든다. 끼니마다 따로 만들어서 같은 음식이 여러 끼니에 나올 수 있다.
     *  capped=true(1끼·2끼)면 한 끼 목표를 MAX_MEAL_KCAL로 제한하고, 하루 합계가 기초대사량보다 낮아지면 기초대사량 하한을 풀며, 단백질 목표도 같은 비율로 낮춘다 */
    private MealPick buildMealPick(List<FoodDb> all, int[] idxs, double[] ratios, boolean capped, List<String> avoid, int target, String foodFocus, Integer proteinTarget, Integer bmr, Map<String, Set<String>> fav) {
        Map<String, Integer> targets = new LinkedHashMap<>();
        Map<String, List<Map<String, Object>>> mealCombos = new LinkedHashMap<>();
        Map<String, Set<Long>> idsByMeal = new LinkedHashMap<>();
        Map<Long, Map<String, Object>> union = new LinkedHashMap<>();   // food_id → 이름·칼로리 (AI 응답 확인용)

        int[] mealTargets = new int[idxs.length];
        int totalTarget = 0;
        for (int k = 0; k < idxs.length; k++) {
            int mt = (int) Math.round(target * ratios[k]);
            mealTargets[k] = capped ? Math.min(mt, MAX_MEAL_KCAL) : mt;
            totalTarget += mealTargets[k];
        }
        // 1끼·2끼에서 한 끼 상한 때문에 하루 합계가 기초대사량보다 낮아지면 기초대사량 하한을 풀어야 조합이 나온다
        boolean relaxBmr = capped && bmr != null && totalTarget < bmr;
        double maxTol = 0;
        boolean proteinRelaxed = false;
        boolean lowered = false;   // 12/08 조합이 모자라 한 끼 목표를 낮춘 끼니가 있는지 (1끼·2끼)

        for (int k = 0; k < idxs.length; k++) {
            int i = idxs[k];
            String ko = MEAL_KO[i];
            Set<String> favNames = fav == null ? Set.of() : fav.getOrDefault(ko, Set.of());   // 12/09 이 끼니에 같은 요일 자주 먹는 음식 이름
            int mealTarget = mealTargets[k];
            double share = capped ? mealTarget / (double) target : ratios[k];   // 하루 목표 중 이 끼니가 차지하는 비율
            double minProtein = proteinTarget == null ? 0 : proteinTarget * share * COMBO_PROTEIN_MIN_RATIO;

            // 기초대사량 하한: 모든 끼니 조합이 '기초대사량 × 끼니 비율' 이상이면 어떤 조합을 골라도 하루 합계가 기초대사량 이상 (비율 합 100%)
            // 1끼·2끼는 한 끼 상한 때문에 비율 합이 100%가 아닐 수 있어, 실제 끼니 목표의 비중으로 나눈다
            double bmrShare = capped ? mealTarget / (double) totalTarget : ratios[k];
            int minKcal = bmr == null || relaxBmr ? 0 : (int) Math.ceil(bmr * bmrShare);
            ComboResult cr = buildCombos(all, i, mealTarget, avoid, foodFocus, minProtein, minKcal, favNames);
            maxTol = Math.max(maxTol, cr.tol());
            proteinRelaxed |= cr.proteinRelaxed();
            List<Combo> combos = pickDiverse(cr.combos(), mealTarget, foodFocus, favNames);
            // 12/08 1끼·2끼: 목표 칼로리에 맞는 조합이 모자라면(저칼로리 음식만으로는 한 끼를 크게 못 채움 등) 오류를 내지 않고
            //  한 끼 목표를 15%씩 낮춰 다시 만든다 (기초대사량 하한은 풀고, 하루 합계가 기초대사량보다 낮으면 안내 문구가 나온다)
            int baseTarget = mealTarget;
            for (double f = 0.85; capped && combos.size() < MIN_COMBOS_PER_MEAL && f >= 0.35; f -= 0.15) {
                mealTarget = (int) Math.round(baseTarget * f);
                double lowShare = mealTarget / (double) target;
                double lowProtein = proteinTarget == null ? 0 : proteinTarget * lowShare * COMBO_PROTEIN_MIN_RATIO;
                cr = buildCombos(all, i, mealTarget, avoid, foodFocus, lowProtein, 0, favNames);
                maxTol = Math.max(maxTol, cr.tol());
                proteinRelaxed |= cr.proteinRelaxed();
                combos = pickDiverse(cr.combos(), mealTarget, foodFocus, favNames);
                lowered = true;
                log.info("[추천] {} 조합 부족 → 한 끼 목표를 {}kcal로 낮춰 다시 만듦 (조합 {}개)", ko, mealTarget, combos.size());
            }
            if (combos.size() < MIN_COMBOS_PER_MEAL)
                throw new IllegalStateException("추천에 쓸 " + ko + " 음식 데이터가 부족해요");
            targets.put(ko, mealTarget);
            mealTargets[k] = mealTarget;

            List<Map<String, Object>> comboMaps = new ArrayList<>();
            Set<Long> ids = new LinkedHashSet<>();
            for (int n = 0; n < combos.size(); n++) {
                Combo c = combos.get(n);
                comboMaps.add(comboMap(MEAL_PREFIX[i] + (n + 1), c, hasFavorite(c, favNames)));
                for (Item it : c.items()) {
                    ids.add(it.id());
                    union.computeIfAbsent(it.id(), key -> foodMap(it.food(), it.portion(), it.kcal()));
                }
            }
            mealCombos.put(ko, comboMaps);
            idsByMeal.put(ko, ids);
        }
        if (lowered) {   // 낮춘 목표로 하루 합계·기초대사량 하한 해제 여부를 다시 계산
            totalTarget = 0;
            for (int t : mealTargets) totalTarget += t;
            relaxBmr = true;
        }
        return new MealPick(mealCombos, new ArrayList<>(union.values()), idsByMeal, targets,
                totalTarget, capped, relaxBmr, maxTol, proteinRelaxed);
    }

    /** 한 끼니의 조합 후보를 넉넉히 만든다 (5개 이상 나오면 거기서 멈춤).
     *  12/01: 조합이 모자라면 오류를 내지 않고 조건을 한 단계씩 풀어 다시 시도한다.
     *   1단계: 칼로리 허용 폭 ±10% → ±15% → ±20% → ±30% (단백질·기초대사량 하한 유지)
     *   2단계: 단백질 하한 해제
     *  목표 태그(rec_goal)가 없는 음식은 어떤 단계에서도 쓰지 않는다.
     *  어느 단계에서든 5개가 나오면 바로 그 결과를 쓰고, 끝까지 모자라면 가장 많이 나온 결과를 돌려준다.
     *  실제로 쓴 허용 폭·단백질 하한 해제 여부도 함께 돌려줘서 AI 서버 검사가 같은 기준을 쓰게 한다. */
    private ComboResult buildCombos(List<FoodDb> all, int mealIdx, int mealTarget, List<String> avoid, String focus, double minProtein, int minKcal, Set<String> favNames) {
        Role[][] templates = mealIdx == 0 ? TEMPLATES_BREAKFAST : mealIdx == MEAL_KO.length - 1 ? TEMPLATES_SNACK : TEMPLATES_MAIN;
        int minSides = mealIdx == MEAL_KO.length - 1 ? 0 : MIN_SIDE_DISHES;   // 간식은 반찬 규칙 없음

        List<Combo> best = new ArrayList<>();
        double bestTol = COMBO_KCAL_TOLERANCES[0];
        boolean bestRelaxed = false;
        Map<Role, List<Item>> pool = poolFor(all, MEAL_CODE[mealIdx], mealTarget, avoid, focus);   // 목표 태그가 있는 음식만
        for (int stage = 0; stage < 2; stage++) {   // 0: 단백질 하한 유지 → 1: 해제
            if (stage == 1 && minProtein <= 0) break;   // 풀 하한이 없으면 같은 시도를 되풀이하지 않음
            double protein = stage == 0 ? minProtein : 0;
            for (double tol : COMBO_KCAL_TOLERANCES) {
                List<Combo> found = generate(pool, templates, mealTarget, tol, protein, minKcal, minSides, favNames);
                if (found.size() >= COMBOS_PER_MEAL) return new ComboResult(found, tol, stage == 1);
                if (found.size() > best.size()) { best = found; bestTol = tol; bestRelaxed = stage == 1; }
            }
            if (best.size() >= MIN_COMBOS_PER_MEAL) return new ComboResult(best, bestTol, bestRelaxed);   // 3개 이상이면 이 단계에서 충분 (더 풀지 않음)
        }
        if (best.size() < MIN_COMBOS_PER_MEAL) {   // 진단용: "음식 데이터가 부족해요"가 뜰 때 서버 로그에서 이유를 확인
            Map<Role, Integer> sizes = new EnumMap<>(Role.class);
            pool.forEach((r, l) -> sizes.put(r, l.size()));
            log.warn("[추천] 조합 부족: 끼니={} 목표={}kcal 최소kcal(기초대사량 하한)={} 최소단백질={}g 못먹는음식={} 방향={} 역할별 후보 수={} 만들어진 조합={}개",
                    MEAL_KO[mealIdx], mealTarget, minKcal, Math.round(minProtein), avoid, focus, sizes, best.size());
        }
        return new ComboResult(best, bestTol, bestRelaxed);   // 그래도 모자라면 있는 만큼만 (호출한 쪽에서 3개 미만이면 오류)
    }

    /** 이 끼니에 쓸 수 있는 음식을 역할별로 모은다 (목표 태그가 맞는 음식만) */
    private Map<Role, List<Item>> poolFor(List<FoodDb> all, String mealCode, int mealTarget, List<String> avoid, String focus) {
        double widest = COMBO_KCAL_TOLERANCES[COMBO_KCAL_TOLERANCES.length - 1];
        int maxKcal = Math.min(MAX_FOOD_KCAL, (int) Math.round(mealTarget * (1 + widest)) + COMBO_MIN_SLACK);   // 이보다 큰 음식은 어떤 조합에도 못 들어감
        Map<Role, List<Item>> pool = new EnumMap<>(Role.class);
        for (FoodDb f : all) {
            if (!hasMealType(f, mealCode)) continue;
            if (EXCLUDE_FOOD_CATEGORIES.contains(f.getFoodCategory())) continue;
            if (containsAny(f.getFoodName(), avoid)) continue;
            if (!fitsGoal(f, focus)) continue;   // rec_goal이 NULL이거나 목표에 안 맞으면 추천 후보가 아님 (먹은 음식 기록용으로만 사용)

            BigDecimal portion = portionOf(f);
            int kcal = kcalOf(f, portion);
            if (kcal < 0 || kcal > maxKcal) continue;
            BigDecimal base = f.getServingSizeG();
            double protein = nutrient(f.getProtein(), portion, base);
            double carbs = nutrient(f.getCarbs(), portion, base);
            double fat = nutrient(f.getFat(), portion, base);
            Role role = roleOf(f, kcal, protein, carbs);
            if (role == null) continue;
            pool.computeIfAbsent(role, k -> new ArrayList<>())
                .add(new Item(f, portion, kcal, protein, carbs, fat, portion.doubleValue(), role));
        }
        return pool;
    }

    /** 음식의 역할. 분류가 기본이고, 한 그릇 음식·전분 채소·단백질 국은 영양 수치로 바꿈. 조합에 못 쓰는 분류면 null */
    private static Role roleOf(FoodDb f, int kcal, double protein, double carbs) {
        String cat = f.getFoodCategory();
        Role base = ROLE_BY_CATEGORY.get(cat);
        if (base == null) return null;
        if (COMPLETE_CATEGORIES.contains(cat) && kcal >= COMPLETE_MIN_KCAL && protein >= COMPLETE_MIN_PROTEIN_G) return Role.COMPLETE;
        if ("채소".equals(cat) && carbs >= STARCHY_CARBS_G) return Role.STAPLE;
        if (base == Role.SOUP && protein >= SOUP_MAIN_MIN_PROTEIN_G && kcal >= SOUP_MAIN_MIN_KCAL) return Role.SOUP_MAIN;
        return base;
    }

    /** 조합 틀대로 무작위로 음식을 뽑아 보고, 칼로리·단백질 조건에 맞는 조합만 모은다 (같은 조합은 한 번만) */
    private List<Combo> generate(Map<Role, List<Item>> pool, Role[][] templates, int mealTarget, double tol, double minProtein, int minKcal, int minSides, Set<String> favNames) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double slack = Math.max(mealTarget * tol, COMBO_MIN_SLACK);
        // 기초대사량 하한이 끼니 상한(목표+여유)보다 높으면(= 목표 칼로리 자체가 기초대사량보다 낮은 경우) 조합이 하나도 안 나오므로 상한까지만 요구
        int floor = Math.min(minKcal, (int) Math.floor(mealTarget + slack));
        Map<String, Combo> out = new LinkedHashMap<>();
        // 12/09 같은 요일에 자주 먹는 음식이 든 조합이 후보에 충분히 나오도록, 그 음식이 있는 역할에서는 3번 중 1번꼴로 그 음식을 먼저 뽑는다
        Map<Role, List<Item>> favPool = new EnumMap<>(Role.class);
        if (favNames != null && !favNames.isEmpty()) {
            for (Map.Entry<Role, List<Item>> e : pool.entrySet())
                for (Item it : e.getValue())
                    if (favNames.contains(it.food().getFoodName())) favPool.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(it);
        }
        for (int t = 0; t < COMBO_TRIES; t++) {
            Role[] tpl = templates[rnd.nextInt(templates.length)];
            List<Item> picked = new ArrayList<>();
            boolean ok = true;
            for (Role r : tpl) {
                List<Item> list = pool.get(r);
                if (list == null || list.isEmpty()) { ok = false; break; }
                Item it = list.get(rnd.nextInt(list.size()));
                List<Item> favList = favPool.get(r);
                if (favList != null && rnd.nextInt(3) == 0) it = favList.get(rnd.nextInt(favList.size()));
                for (Item p : picked) {
                    // 같은 음식 두 번 금지, 어울리지 않는 단백질 짝 금지, 비슷한 음식(닭가슴살 종류·잎채소 등) 두 개 금지
                    if (p.id() == it.id() || !proteinPairOk(p, it) || sameFoodGroup(p, it)) ok = false;
                }
                if (!ok) break;
                picked.add(it);
            }
            if (!ok) continue;
            if (sideDishCount(picked) < minSides) continue;   // 반찬 1개 이상 (아침·점심·저녁)

            int kcal = 0;
            double protein = 0, carbs = 0, fat = 0, grams = 0;
            for (Item it : picked) { kcal += it.kcal(); protein += it.protein(); carbs += it.carbs(); fat += it.fat(); grams += it.grams(); }
            if (Math.abs(kcal - mealTarget) > slack) continue;
            if (protein < minProtein) continue;
            if (kcal < floor) continue;     // 기초대사량 하한

            List<Long> idList = new ArrayList<>();
            for (Item it : picked) idList.add(it.id());
            Collections.sort(idList);
            out.putIfAbsent(idList.toString(), new Combo(picked, kcal, protein, carbs, fat, grams));
        }
        return new ArrayList<>(out.values());
    }

    /** 조합의 반찬 개수: 고기·생선·계란·두부 같은 단백질 반찬 + 채소·나물·김치·해조류. 국·주식·과일·유제품·보충식품은 세지 않음 */
    private static int sideDishCount(List<Item> items) {
        int n = 0;
        for (Item it : items) {
            if (it.role() == Role.VEG) n++;
            else if (it.role() == Role.PROTEIN && !NOT_SIDE_CATEGORIES.contains(it.food().getFoodCategory())) n++;
        }
        return n;
    }

    /** 단백질 반찬 두 개를 한 조합에 같이 쓸 수 있는지. '고기·생선 + 계란·두부·유제품·보충식품'이거나, 곁들임 단백질끼리 분류가 다를 때만 (참치회 + 닭다리살 같은 조합 방지) */
    private static boolean proteinPairOk(Item a, Item b) {
        if (a.role() != Role.PROTEIN || b.role() != Role.PROTEIN) return true;
        boolean sa = SIDE_PROTEIN_CATEGORIES.contains(a.food().getFoodCategory());
        boolean sb = SIDE_PROTEIN_CATEGORIES.contains(b.food().getFoodCategory());
        if (sa != sb) return true;
        return sa && !java.util.Objects.equals(a.food().getFoodCategory(), b.food().getFoodCategory());
    }

    /** 두 음식이 같은 비슷한 음식 묶음(SIMILAR_FOOD_GROUPS)에 들어가는지 (예: 닭가슴살(구운것)과 닭가슴살 샐러드, 상추와 양상추) */
    private static boolean sameFoodGroup(Item a, Item b) {
        String ga = foodGroupOf(a.food().getFoodName());
        return ga != null && ga.equals(foodGroupOf(b.food().getFoodName()));
    }

    /** 음식 이름이 속한 비슷한 음식 묶음 이름. 어느 묶음에도 없으면 null */
    private static String foodGroupOf(String name) {
        if (name == null) return null;
        for (Map.Entry<String, List<String>> e : SIMILAR_FOOD_GROUPS.entrySet()) {
            for (String word : e.getValue()) {
                if (name.contains(word)) return e.getKey();
            }
        }
        return null;
    }

    /** 점수가 높은 순으로 5개 고르되, 대표 음식(단백질이 가장 많은 음식)이 겹치지 않게 다양하게 */
    private List<Combo> pickDiverse(List<Combo> found, int mealTarget, String focus, Set<String> favNames) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        List<Scored> list = new ArrayList<>();
        for (Combo c : found) list.add(new Scored(c, comboScore(c, mealTarget, focus) + rnd.nextDouble() * 0.15));   // 조금 섞어서 매번 다르게
        list.sort(Comparator.comparingDouble(Scored::score).reversed());

        List<Combo> out = new ArrayList<>();
        Set<Long> anchors = new HashSet<>();
        // 12/09 같은 요일에 자주 먹는 음식이 든 조합을 먼저 넣는다 (칼로리·단백질 조건은 조합을 만들 때 이미 통과한 것들).
        //  자주 먹는 음식을 더 많이 담은 조합부터, 같으면 점수 높은 순. (현미밥처럼 늘 먹는 음식 때문에 거의 모든 조합이 해당돼도 여러 개를 담은 조합이 앞서도록)
        if (favNames != null && !favNames.isEmpty()) {
            List<Scored> favs = new ArrayList<>();
            for (Scored s : list) if (favoriteCount(s.combo(), favNames) > 0) favs.add(s);
            favs.sort(Comparator.comparingInt((Scored s) -> favoriteCount(s.combo(), favNames)).reversed()
                    .thenComparing(Comparator.comparingDouble(Scored::score).reversed()));
            for (Scored s : favs) {
                if (out.size() >= FAVORITE_COMBOS) break;
                out.add(s.combo());
                anchors.add(anchorOf(s.combo()));
            }
        }
        for (Scored s : list) {
            if (out.size() >= COMBOS_PER_MEAL) break;
            if (out.contains(s.combo())) continue;
            if (anchors.add(anchorOf(s.combo()))) out.add(s.combo());
        }
        for (Scored s : list) {   // 대표 음식이 겹쳐도 5개가 안 되면 점수 순으로 채움
            if (out.size() >= COMBOS_PER_MEAL) break;
            if (!out.contains(s.combo())) out.add(s.combo());
        }
        return out;
    }

    /** 조합 점수: 끼니 목표 칼로리에 가까울수록, 단백질 비율이 높을수록 높음. 체중 감량이면 같은 양에 열량이 낮은 조합을 조금 더 우대 */
    private static double comboScore(Combo c, int mealTarget, String focus) {
        double closeness = 1.0 - Math.abs(c.kcal() - mealTarget) / (double) Math.max(1, mealTarget);
        double proteinRatio = c.kcal() > 0 ? c.protein() * 4 / c.kcal() : 0;
        double score = closeness + 0.6 * proteinRatio;
        if (FOCUS_LOW_KCAL.equals(focus) && c.grams() > 0) score -= 0.1 * c.kcal() / c.grams();
        return score;
    }

    /** 조합의 대표 음식 id (단백질이 가장 많은 음식) */
    private static long anchorOf(Combo c) {
        return Collections.max(c.items(), Comparator.comparingDouble(Item::protein).thenComparingInt(Item::kcal)).id();
    }

    /** AI에게 보낼 조합 정보 (id 예: B1 = 아침 1번). 칼로리·영양은 음식 1인분 값을 더한 것 */
    private static Map<String, Object> comboMap(String id, Combo c, boolean favorite) {
        List<Long> foodIds = new ArrayList<>();
        List<Map<String, Object>> items = new ArrayList<>();
        for (Item it : c.items()) {
            foodIds.add(it.id());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("food_id", it.food().getFoodId());
            m.put("name", it.food().getFoodName());
            m.put("amount", it.portion().stripTrailingZeros().toPlainString() + it.food().getServingUnit());   // 예: 210g
            m.put("kcal", it.kcal());
            m.put("protein_g", round1(it.protein()));
            items.add(m);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("food_ids", foodIds);
        m.put("items", items);
        m.put("kcal", c.kcal());
        m.put("protein_g", round1(c.protein()));
        m.put("carbs_g", round1(c.carbs()));
        m.put("fat_g", round1(c.fat()));
        if (favorite) m.put("favorite", true);   // 12/09 같은 요일에 자주 먹는 음식이 든 조합 (AI가 우선 고름)
        return m;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    /** 12/10 foodMap의 영양 값(g). 없으면 0 */
    private static double gramsOf(Object v) {
        return v instanceof Number n ? n.doubleValue() : 0.0;
    }

    /** 목표 태그(food_db.rec_goal)가 이 목표에 맞는지. DIET=다이어트 / MUSCLE=운동 / BOTH=둘 다 / NULL=추천 안 함. 목표가 없으면 태그가 있는 음식은 모두 통과 */
    private static boolean fitsGoal(FoodDb f, String focus) {
        String t = f.getRecGoal();
        if (t == null || t.isBlank()) return false;                 // 추천하지 않는 음식 (먹은 음식 기록용으로만 사용)
        if (focus == null) return true;
        if (GOAL_TAG_BOTH.equals(t)) return true;
        return (FOCUS_LOW_KCAL.equals(focus) ? GOAL_TAG_DIET : GOAL_TAG_MUSCLE).equals(t);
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
            if (isStretch(e)) continue;
            if (containsAny(e.getExerciseName(), avoid) || avoidsBodyPart(e, avoid)) continue;   // 12/09 '하체운동'처럼 부위를 쓴 것도 뺌
            if (!atPlace(e, place)) continue;
            int n = perCategory.getOrDefault(e.getCategory(), 0);
            if (n >= EXERCISES_PER_CATEGORY) continue;
            perCategory.put(e.getCategory(), n + 1);
            picked.add(e);
        }
        if (picked.isEmpty()) throw new IllegalStateException("고른 장소(" + place + ")에서 추천할 운동이 없어요. 장소나 못 하는 운동을 바꿔 보세요");
        return picked;
    }

    /** 12/09 못 하는 운동에 '하체', '하체운동', '상체', '복근'처럼 부위 이름을 쓴 경우 그 부위(exercise_db.body_part) 운동을 뺀다.
     *  (이름에 그 글자가 든 운동만 빼던 예전 방식으로는 '하체운동'을 써도 스쿼트·런지가 그대로 추천됐다)
     *  '전신' 운동(러닝·줄넘기 등)은 어느 부위에도 넣지 않는다. 빼려면 운동 이름을 직접 쓰면 된다. */
    private static final Map<String, Set<String>> AVOID_BODY_PARTS = Map.ofEntries(
            Map.entry("하체", Set.of("하체", "둔근")),
            Map.entry("다리", Set.of("하체", "둔근")),
            Map.entry("허벅지", Set.of("하체")),
            Map.entry("엉덩이", Set.of("둔근")),
            Map.entry("둔근", Set.of("둔근")),
            Map.entry("상체", Set.of("가슴", "등", "어깨", "팔")),
            Map.entry("가슴", Set.of("가슴")),
            Map.entry("등", Set.of("등")),
            Map.entry("어깨", Set.of("어깨")),
            Map.entry("팔", Set.of("팔")),
            Map.entry("복근", Set.of("복부", "코어")),
            Map.entry("복부", Set.of("복부", "코어")),
            Map.entry("코어", Set.of("복부", "코어")));

    /** 못 하는 운동 목록 중 하나가 이 운동의 부위를 가리키는지. '하체 운동'·'하체운동'·'하체' 모두 같은 뜻으로 본다 (글자가 정확히 부위 이름일 때만) */
    private static boolean avoidsBodyPart(ExerciseDb e, List<String> avoid) { return avoidsBodyPart(e.getBodyPart(), avoid); }

    /** 12/09 CoachingService(챗봇 '오늘만 빼기')에서도 쓰려고 부위 이름만 받는 버전을 따로 둠 */
    public static boolean avoidsBodyPart(String part, List<String> avoid) {
        if (part == null || avoid == null) return false;
        for (String w : avoid) {
            if (w == null) continue;
            String k = w.replaceAll("\\s+", "");
            if (k.endsWith("운동")) k = k.substring(0, k.length() - 2);
            Set<String> parts = AVOID_BODY_PARTS.get(k);
            if (parts != null && parts.contains(part.trim())) return true;
        }
        return false;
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

    private static boolean isStretch(ExerciseDb e) {
        return e.getCategory() != null && e.getCategory().contains(CAT_STRETCH);
    }

    /**
     * 스트레칭 후보. 스트레칭은 항상 맨 위에 들어가야 해서 '못 하는 운동' 목록으로는 거르지 않는다
     * (exercise_db의 스트레칭이 '스트레칭' 하나뿐이라, 목록에 '스트레칭'이나 그 일부 글자가 있으면 통째로 사라졌음).
     * 고른 장소에서 할 수 있는 것을 먼저 찾고, 하나도 없으면 장소 조건을 풀어서라도 찾는다
     */
    private List<ExerciseDb> pickStretching(List<ExerciseDb> allExercises, String place) {
        List<ExerciseDb> out = new ArrayList<>();
        List<ExerciseDb> anyPlace = new ArrayList<>();
        for (ExerciseDb e : allExercises) {
            if (!isStretch(e)) continue;
            anyPlace.add(e);
            if (atPlace(e, place)) out.add(e);
        }
        if (out.isEmpty() && !anyPlace.isEmpty()) {
            log.info("스트레칭: 고른 장소({})에서 할 수 있는 것이 없어 장소 조건 없이 추천해요", place);
            out = anyPlace;
        }
        if (out.isEmpty()) log.warn("스트레칭 후보가 없어요 (exercise_db에 '{}' 분류가 있는지 확인)", CAT_STRETCH);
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
        Map<Long, double[]> macros = new HashMap<>();   // 12/10 food_id → {탄수화물, 단백질, 지방} (g, 1인분 기준)
        for (Map<String, Object> f : foodList) {
            long id = ((Number) f.get("food_id")).longValue();
            names.put(id, (String) f.get("name"));
            kcals.put(id, ((Number) f.get("kcal")).intValue());
            macros.put(id, new double[]{gramsOf(f.get("carbs_g")), gramsOf(f.get("protein_g")), gramsOf(f.get("fat_g"))});
        }

        // 끼니는 후보를 만든 끼니(아침·점심·저녁·간식, 간식을 뺐으면 아침·점심·저녁)가 한 번씩 (AI 서버도 확인하지만 스프링에서 한 번 더)
        List<String> types = new ArrayList<>();
        for (AiRecommendDto.Meal meal : res.meals) types.add(meal.type);
        Set<String> expected = idsByMeal.keySet();
        if (types.size() != expected.size() || !expected.containsAll(types))
            throw new AiServerException("추천 끼니가 후보 끼니 한 번씩이 아니에요 (" + types + ", 기대: " + expected + ")");

        Set<Integer> usedFoodIds = new HashSet<>();
        Map<Long, Set<String>> usedIn = new HashMap<>();   // food_id → 쓰인 끼니 이름들
        for (AiRecommendDto.Meal meal : res.meals) {
            int sum = 0;
            double carbs = 0, protein = 0, fat = 0;   // 12/10 이 끼니 탄단지 합
            Set<Long> allowed = idsByMeal.get(meal.type);
            for (Long id : meal.foodIds) {
                String name = names.get(id);
                if (name == null) throw new AiServerException("추천에 후보에 없는 음식이 들어 있어요 (food_id=" + id + ")");
                if (allowed == null || !allowed.contains(id))
                    throw new AiServerException("추천 음식이 그 끼니 후보가 아니에요 (" + meal.type + ", " + name + ")");
                usedIn.computeIfAbsent(id, k -> new HashSet<>()).add(meal.type);
                meal.foodNames.add(name);
                sum += kcals.get(id);
                double[] mc = macros.get(id);
                carbs += mc[0]; protein += mc[1]; fat += mc[2];
                usedFoodIds.add(id.intValue());
            }
            meal.kcal = sum;
            meal.carbsG = (int) Math.round(carbs);
            meal.proteinG = (int) Math.round(protein);
            meal.fatG = (int) Math.round(fat);
        }

        // (12/01) 같은 음식이 여러 끼니에 나와도 됨 (예: 점심·저녁 현미밥) → '하루 한 번' 검사는 뺐다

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

    private static boolean isExerciseOnly(ProfileDto p) {
        return p != null && "EXERCISE".equals(p.coachingScope);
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

    /** 못 먹는 음식이 많아서 후보가 모자란 경우, 데이터 탓처럼 보이지 않게 원인을 알려 주는 문장으로 바꾼다. 그 밖의 오류는 그대로 */
    private static final int AVOID_MANY = 10;   // 못 먹는 음식이 이 개수 이상이면 '목록이 많아서'라고 안내

    private static IllegalStateException avoidShortage(IllegalStateException e, int foreverCount) {
        String msg = e.getMessage();
        String head = "추천에 쓸 ";
        String tail = " 음식 데이터가 부족해요";
        if (foreverCount < AVOID_MANY || msg == null || !msg.startsWith(head) || !msg.endsWith(tail)) return e;
        String meal = msg.substring(head.length(), msg.length() - tail.length());
        return new IllegalStateException("못 먹는 음식(" + foreverCount + "개)을 빼고 나니 " + meal
                + "에 추천할 음식이 부족해요. 못 먹는 음식 목록을 줄여 보세요");
    }

    /** 영구 목록 + 오늘만 목록을 합쳐서 같은 필터(containsAny)에 넣는다. 중복은 뺀다 */
    private static List<String> mergeNames(List<String> forever, List<String> todayOnly) {
        if (todayOnly == null || todayOnly.isEmpty()) return forever;
        List<String> all = new ArrayList<>(forever);
        for (String n : todayOnly) if (!all.contains(n)) all.add(n);
        return all;
    }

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