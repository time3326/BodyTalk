package com.smhrd.service;

import com.smhrd.dto.*;
import com.smhrd.entity.BodyComposition;
import com.smhrd.entity.ChatbotLog;
import com.smhrd.entity.ConsentHistory;
import com.smhrd.entity.CustomerInquiry;
import com.smhrd.entity.ExerciseDb;
import com.smhrd.entity.ExerciseLog;
import com.smhrd.entity.MealLog;
import com.smhrd.entity.Member;
import com.smhrd.entity.MemberGoal;
import com.smhrd.entity.MemberPreference;
import com.smhrd.entity.MemberProfile;
import com.smhrd.repository.BodyCompositionRepository;
import com.smhrd.repository.ChatbotLogRepository;
import com.smhrd.repository.ConsentHistoryRepository;
import com.smhrd.repository.CustomerInquiryRepository;
import com.smhrd.repository.ExerciseDbRepository;
import com.smhrd.repository.ExerciseLogRepository;
import com.smhrd.repository.MealLogRepository;
import com.smhrd.repository.MemberGoalRepository;
import com.smhrd.repository.MemberPreferenceRepository;
import com.smhrd.repository.MemberProfileRepository;
import com.smhrd.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 화면에 필요한 값을 DB에서 읽어 오는 자리. (읽기 전용)
 *
 * TODO(백엔드): 엔티티·리포지토리를 만든 뒤 각 메서드를 실제 조회로 바꾸기.
 *  - 괄호 안은 ERD 테이블 이름
 *  - memberId는 로그인한 회원 아이디 (세션)
 *  - DTO는 dto 패키지. 화면은 DTO 필드 이름만 쓰므로, 엔티티 → DTO로 옮겨 담아 주면 된다.
 *
 * 지금은 모든 메서드가 빈 값(null, 빈 목록)을 돌려준다 → 화면은 "아직 기록이 없어요" 상태로 보인다.
 */
@Service
public class PageDataService {

    // 11/18 오늘 영양의 목표 칼로리 = 데일리 챌린지와 같은 계산. 생성자는 그대로 두려고 필드로 받음
    @Autowired @Lazy
    private DailyService daily;

    // 11/20 AI 코치 대화 읽기 (chatbot_log). 생성자는 그대로 두려고 필드로 받음
    @Autowired
    private ChatbotLogRepository chatLogs;

    private final MemberRepository members;
    private final BodyCompositionRepository bodies;
    private final MemberGoalRepository goals;
    private final CustomerInquiryRepository inquiries;
    private final MemberProfileRepository profiles;
    private final ConsentHistoryRepository consents;
    private final ExerciseDbRepository exerciseDb;
    private final ExerciseLogRepository exerciseLogs;
    private final MemberPreferenceRepository prefs;
    private final MealLogRepository mealLogs;

    /** meal_log.meal_type → 화면에 쓰는 끼니 이름 (보여 주는 순서대로) */
    private static final Map<String, String> MEAL_NAMES = new LinkedHashMap<>();
    static {
        MEAL_NAMES.put("BREAKFAST", "아침");
        MEAL_NAMES.put("LUNCH", "점심");
        MEAL_NAMES.put("DINNER", "저녁");
        MEAL_NAMES.put("SNACK", "간식");
    }

    public PageDataService(MemberRepository members, BodyCompositionRepository bodies, MemberGoalRepository goals,
                           CustomerInquiryRepository inquiries, MemberProfileRepository profiles,
                           ConsentHistoryRepository consents, ExerciseDbRepository exerciseDb,
                           ExerciseLogRepository exerciseLogs, MemberPreferenceRepository prefs,
                           MealLogRepository mealLogs) {
        this.members = members;
        this.bodies = bodies;
        this.goals = goals;
        this.inquiries = inquiries;
        this.profiles = profiles;
        this.consents = consents;
        this.exerciseDb = exerciseDb;
        this.exerciseLogs = exerciseLogs;
        this.prefs = prefs;
        this.mealLogs = mealLogs;
    }

    // ---------- 회원 ----------
    /**
     * 회원 정보 (member). 없는 아이디면 null.
     * TODO(백엔드): medicationName, sensitiveConsent·consentDate(consent_history), plan, chatUsedToday(오늘 chatbot_log 수)
     */
    public MemberDto member(String memberId) {
        if (memberId == null) return null;
        Member m = members.findById(memberId).orElse(null);
        if (m == null) return null;

        MemberDto d = new MemberDto();
        d.memberId = m.getMemberId();
        d.nickname = m.getNickname();
        d.gender = m.getGender();
        d.birthDate = m.getBirthDate();
        d.height = m.getHeight() == null ? null : m.getHeight().doubleValue();
        d.role = m.getRole();
        d.joinDate = m.getJoinedAt() == null ? null : m.getJoinedAt().toLocalDate();
        d.medicationType = m.getMedicationType();
        d.medicationStatus = m.getMedicationStatus();
        d.avatarNo = m.getAvatarNo();   // 12/2 내 만두

        // 민감정보 동의 (consent_history SENSITIVE, 철회 안 된 최신 1건)
        ConsentHistory c = consents
                .findFirstByMember_MemberIdAndConsentTypeAndWithdrawnAtIsNullOrderByAgreedAtDesc(memberId, "SENSITIVE")
                .orElse(null);
        d.sensitiveConsent = c != null && c.isAgreed();
        d.consentDate = c == null || c.getAgreedAt() == null ? null : c.getAgreedAt().toLocalDate();
        return d;
    }

    /** 진행 중인 목표 (member_goal) + 최근 체중, 주당 변화량, 예상 도달일 */
    public GoalDto goal(String memberId) {
        if (memberId == null) return null;
        // 진행 중(IN_PROGRESS) 목표 중 가장 최근에 만든 것 (goal_id가 가장 큰 것)
        MemberGoal g = goals.findByMember_MemberIdAndGoalStatus(memberId, "IN_PROGRESS").stream()
                .max(Comparator.comparing(MemberGoal::getGoalId))
                .orElse(null);
        if (g == null) return null;

        GoalDto d = new GoalDto();
        d.goalType = g.getGoalType();
        d.goalStatus = g.getGoalStatus();
        d.startWeight = g.getStartWeight() == null ? null : g.getStartWeight().doubleValue();
        d.targetWeight = g.getTargetWeight() == null ? null : g.getTargetWeight().doubleValue();
        d.startDate = g.getStartDate();
        d.targetDate = g.getTargetDate();
        d.startMuscle = g.getStartMuscleMass() == null ? null : g.getStartMuscleMass().doubleValue();
        // 11/19 탄탄한 몸: 목표·시작 체지방률
        d.targetFatRate = g.getTargetBodyFatRate() == null ? null : g.getTargetBodyFatRate().doubleValue();
        d.startFatRate = fatRate(g.getStartBodyFatMass(), g.getStartWeight());
        // 현재 체중·골격근·체지방률 = 최근 체성분 기록
        bodies.findFirstByMember_MemberIdOrderByInputDateDesc(memberId).ifPresent(b -> {
            d.currentWeight = b.getWeight() == null ? null : b.getWeight().doubleValue();
            d.currentMuscle = b.getSkeletalMuscleMass() == null ? null : b.getSkeletalMuscleMass().doubleValue();
            d.currentFatRate = fatRate(b.getBodyFatMass(), b.getWeight());
        });
        pace(d, memberId);
        return d;
    }

    /** 11/19 체지방률 % = 체지방량 ÷ 체중 × 100 (소수 첫째 자리). 값이 없으면 null */
    public static Double fatRate(java.math.BigDecimal fatMass, java.math.BigDecimal weight) {
        if (fatMass == null || weight == null || weight.signum() <= 0) return null;
        return Math.round(fatMass.doubleValue() / weight.doubleValue() * 1000) / 10.0;
    }

    /**
     * 11/18 주당 변화량(weeklyPace)과 예상 도달일(expectedDate). DB 칸 없이 체성분 기록으로 계산.
     *  - 기준 값: 체중 감량 = 체중(kg), 탄탄한 몸 = 체지방률(%, 11/19)
     *  - 속도: 최근 기록과 28일 전 이후 가장 오래된 기록을 비교 (그 기록이 7일도 안 됐으면 목표 시작 값과 비교). 그래도 7일 미만이면 계산 안 함
     *  - 남은 양 ÷ 주당 속도 × 7일 = 최근 측정일부터 걸리는 날. 목표 쪽으로 안 가고 있거나 2년 넘게 걸리면 stalled
     */
    private void pace(GoalDto d, String memberId) {
        boolean muscle = d.muscleGoal();
        Double target = muscle ? d.targetFatRate : d.targetWeight;
        if (target == null) return;
        java.util.function.Function<BodyComposition, Double> val = b -> muscle
                ? fatRate(b.getBodyFatMass(), b.getWeight())
                : (b.getWeight() == null ? null : b.getWeight().doubleValue());
        List<BodyComposition> list = bodies.findByMember_MemberIdOrderByInputDateDesc(memberId).stream()
                .filter(b -> b.getInputDate() != null && val.apply(b) != null)
                .toList();
        if (list.isEmpty()) return;
        BodyComposition last = list.get(0);
        double now = val.apply(last);
        LocalDate nowDate = last.getInputDate();
        // 비교할 예전 값: 28일 안에서 가장 오래된 기록, 없으면 목표 시작 값
        LocalDate refDate = null;
        Double ref = null;
        for (BodyComposition b : list) {
            if (b.getInputDate().isBefore(nowDate.minusDays(28))) break;
            refDate = b.getInputDate();
            ref = val.apply(b);
        }
        Double start = muscle ? d.startFatRate : d.startWeight;
        boolean tooClose = refDate == null || java.time.temporal.ChronoUnit.DAYS.between(refDate, nowDate) < 7;
        if (tooClose && start != null && d.startDate != null) {
            refDate = d.startDate;
            ref = start;
        }
        if (refDate == null || ref == null) { if (muscle) typicalPace(d, now, target, nowDate); return; }
        long days = java.time.temporal.ChronoUnit.DAYS.between(refDate, nowDate);
        if (days < 7) { if (muscle) typicalPace(d, now, target, nowDate); return; }   // 12/10 탄탄한 몸은 보통 속도로 추정
        double perWeek = (now - ref) / days * 7;
        d.weeklyPace = Math.round(perWeek * 100) / 100.0;   // 체지방률은 주 0.05%p처럼 작아서 소수 둘째 자리까지
        double left = target - now;
        if (Math.abs(left) < 0.05) { d.expectedDate = nowDate; return; }   // 이미 도착
        if (muscle && now <= target) { d.expectedDate = nowDate; return; }   // 11/19 체지방률은 목표 이하면 도착
        if (perWeek == 0 || Math.signum(perWeek) != Math.signum(left)) { d.stalled = true; return; }
        long need = Math.round(left / perWeek * 7);
        if (need > 730) { d.stalled = true; return; }
        d.expectedDate = nowDate.plusDays(need);
    }

    /** 12/10 탄탄한 몸 보통 속도: 주 체지방률 0.25%p 감소 (한 달 약 1%p) */
    private static final double TYPICAL_FAT_PACE = 0.25;

    /**
     * 12/10 탄탄한 몸인데 내 속도를 아직 모를 때(첫 체성분뿐이거나 기록 간격이 7일 미만) 보통 속도로 예상 도달일을 추정.
     * 화면은 estimated=true를 보고 "보통 속도라면"이라고 표시. 체중 감량은 이 계산을 쓰지 않음 (예전처럼 비워 둠)
     */
    private void typicalPace(GoalDto d, double now, double target, LocalDate nowDate) {
        if (now <= target) { d.expectedDate = nowDate; return; }   // 이미 목표 이하
        d.expectedDate = nowDate.plusDays(Math.round((now - target) / TYPICAL_FAT_PACE * 7));
        d.estimated = true;
    }

    /**
     * 생활 패턴 (member_profile). 저장한 적 없으면 null → 화면은 "정하지 않음".
     * TODO(백엔드): 못 먹는 음식(member_preference), 운동 환경·지금 하는 루틴은 아직 안 읽음 (DB 칸 미정)
     */
    public ProfileDto profile(String memberId) {
        if (memberId == null) return null;
        MemberProfile p = profiles.findById(memberId).orElse(null);
        if (p == null) return null;

        ProfileDto d = new ProfileDto();
        d.activityLevel = p.getActivityLevel();
        d.coachingScope = p.getCoachingScope();
        d.dailyMealCount = p.getDailyMealCount() == null ? null : p.getDailyMealCount().intValue();
        d.weeklyWorkout = p.getWeeklyWorkoutCount() == null ? 0 : p.getWeeklyWorkoutCount().intValue();   // null = 운동 안 함
        d.avoidFoods = avoidFoods(memberId);
        d.avoidExercises = avoidExercises(memberId);
        d.exercisePlace = exercisePlace(memberId);   // 운동 장소 (설정 화면 코칭 제약에 표시)
        return d;
    }

    /** 못 먹는 음식 (member_preference, AVOID_FOOD). 없으면 빈 목록. 생활 패턴(member_profile)이 없는 회원도 읽을 수 있게 따로 둠 */
    public List<String> avoidFoods(String memberId) { return prefNames(memberId, "AVOID_FOOD"); }

    /** 못 하는 운동 (member_preference, AVOID_EXERCISE) */
    public List<String> avoidExercises(String memberId) { return prefNames(memberId, "AVOID_EXERCISE"); }

    /**
     * 오늘만 제외한 음식 (member_preference, TODAY_NO_FOOD, 오늘 날짜 것만). 지난 날짜는 읽지 않아서 다음 날 자동으로 풀린다.
     * AI 코치 챗봇의 "오늘은 다른 걸로" 요청이 저장한다 (CoachActionService). 못 먹는 음식(영구)과 합쳐서 추천에 쓴다
     */
    public List<String> todayAvoidFoods(String memberId) { return todayNames(memberId, RecordService.TODAY_NO_FOOD); }

    /** 오늘만 제외한 운동 (member_preference, TODAY_NO_EXERCISE, 오늘 날짜 것만) */
    public List<String> todayAvoidExercises(String memberId) { return todayNames(memberId, RecordService.TODAY_NO_EXERCISE); }

    private List<String> todayNames(String memberId, String type) {
        if (memberId == null) return List.of();
        return prefs.findByMember_MemberIdAndPrefTypeAndPrefDateOrderByPrefIdAsc(memberId, type, LocalDate.now()).stream()
                .map(MemberPreference::getItemName).toList();
    }

    /** 하루 운동 시간(분). member_preference의 EXERCISE_MINUTES가 120이면 120, 없거나 그 밖이면 기본 60 */
    public int exerciseMinutes(String memberId) {
        List<String> v = prefNames(memberId, "EXERCISE_MINUTES");
        if (!v.isEmpty()) {
            try {
                int m = Integer.parseInt(v.get(0).trim());
                if (m == 60 || m == 120) return m;
            } catch (NumberFormatException ignored) { }
        }
        return 60;
    }

    /** 운동 장소 (member_preference, EXERCISE_PLACE). 집 / 야외 / 헬스장 중 저장한 값, 없으면 기본 "모두" (장소 필터 없음) */
    public String exercisePlace(String memberId) {
        List<String> v = prefNames(memberId, "EXERCISE_PLACE");
        if (!v.isEmpty()) {
            String p = v.get(0).trim();
            if (RecordService.PLACES.contains(p)) return p;
        }
        return RecommendService.PLACE_ALL;
    }

    private List<String> prefNames(String memberId, String type) {
        if (memberId == null) return List.of();
        return prefs.findByMember_MemberIdAndPrefTypeOrderByPrefIdAsc(memberId, type).stream()
                .map(MemberPreference::getItemName).toList();
    }

    // ---------- 체성분 ----------
    /** 체성분 기록, 최신순 (body_composition) */
    public List<BodyCompDto> bodyHistory(String memberId) {
        if (memberId == null) return List.of();
        return bodies.findByMember_MemberIdOrderByInputDateDesc(memberId).stream().map(this::toDto).toList();
    }

    private BodyCompDto toDto(BodyComposition b) {
        BodyCompDto d = new BodyCompDto();
        d.inputDate = b.getInputDate();
        d.weight = b.getWeight() == null ? null : b.getWeight().doubleValue();
        d.skeletalMuscle = b.getSkeletalMuscleMass() == null ? null : b.getSkeletalMuscleMass().doubleValue();
        d.bodyFatMass = b.getBodyFatMass() == null ? null : b.getBodyFatMass().doubleValue();
        d.bmi = b.getBmi() == null ? null : b.getBmi().doubleValue();
        d.bmr = b.getBasalMetabolicRate();
        d.inputMethod = b.getInputMethod();
        // 체지방률은 테이블에 칸이 없어서 체지방량 ÷ 체중 × 100 으로 계산 (소수 1자리)
        if (d.weight != null && d.bodyFatMass != null && d.weight > 0) {
            d.bodyFatRate = Math.round(d.bodyFatMass / d.weight * 1000) / 10.0;
        }
        return d;
    }

    /**
     * 11/23 내 정보 '지난 기록 캘린더' 값 (JSON 문자열, 화면 스크립트가 읽음).
     * 기록한 모든 날짜(기간 제한 없음): 날짜별 먹은 음식(meal_log) · 한 운동(exercise_log) · 체성분(body_composition)
     * 모양: {"2026-11-23":{"m":[["아침","현미밥",580],...],"e":[["조깅","30분",240],...],"b":[체중,골격근량,체지방량,체지방률]}}
     */
    public String calendarJson(String memberId) {
        if (memberId == null) return "{}";
        LocalDate from = LocalDate.of(2000, 1, 1), to = LocalDate.now();
        Map<LocalDate, StringBuilder[]> days = new java.util.TreeMap<>();   // [0]=식단, [1]=운동, [2]=체성분
        java.util.function.Function<LocalDate, StringBuilder[]> day =
            d -> days.computeIfAbsent(d, k -> new StringBuilder[]{new StringBuilder(), new StringBuilder(), new StringBuilder()});

        List<MealLog> meals = new ArrayList<>(mealLogs.findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(memberId, from, to));
        List<String> order = new ArrayList<>(MEAL_NAMES.keySet());   // 아침 → 점심 → 저녁 → 간식
        meals.sort(Comparator.comparing(MealLog::getLogDate)
            .thenComparing(m -> order.indexOf(m.getMealType()) < 0 ? 99 : order.indexOf(m.getMealType()))
            .thenComparing(MealLog::getLogId));
        for (MealLog m : meals) {
            StringBuilder sb = day.apply(m.getLogDate())[0];
            if (sb.length() > 0) sb.append(',');
            sb.append('[').append(js(MEAL_NAMES.getOrDefault(m.getMealType(), m.getMealType()))).append(',')
              .append(js(m.getFoodName())).append(',')
              .append(m.getCalories() == null ? 0 : Math.round(m.getCalories().doubleValue())).append(']');
        }
        for (ExerciseLog e : exerciseLogs.findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(memberId, from, to)) {
            StringBuilder sb = day.apply(e.getLogDate())[1];
            if (sb.length() > 0) sb.append(',');
            String amount;
            if (e.getSets() != null && e.getReps() != null) amount = e.getSets() + "세트 × " + e.getReps() + "회";
            else if (e.getSets() != null) amount = e.getSets() + "세트" + (e.getDurationMin() != null ? " · " + e.getDurationMin() + "분" : "");
            else amount = e.getDurationMin() != null ? e.getDurationMin() + "분" : "";
            sb.append('[').append(js(e.getExerciseName())).append(',').append(js(amount)).append(',')
              .append(e.getCaloriesBurned() == null ? 0 : Math.round(e.getCaloriesBurned().doubleValue())).append(']');
        }
        for (BodyComposition b : bodies.findByMember_MemberIdOrderByInputDateDesc(memberId)) {
            StringBuilder sb = day.apply(b.getInputDate())[2];
            if (sb.length() > 0) continue;   // 같은 날 여러 개면 하나만
            Double rate = fatRate(b.getBodyFatMass(), b.getWeight());
            sb.append(num(b.getWeight())).append(',').append(num(b.getSkeletalMuscleMass())).append(',')
              .append(num(b.getBodyFatMass())).append(',').append(rate == null ? "null" : rate.toString());
        }

        StringBuilder out = new StringBuilder("{");
        for (Map.Entry<LocalDate, StringBuilder[]> en : days.entrySet()) {
            if (out.length() > 1) out.append(',');
            StringBuilder[] v = en.getValue();
            out.append('"').append(en.getKey()).append("\":{\"m\":[").append(v[0]).append("],\"e\":[").append(v[1]).append(']');
            if (v[2].length() > 0) out.append(",\"b\":[").append(v[2]).append(']');
            out.append('}');
        }
        return out.append('}').toString();
    }

    /** JSON 문자열 값 ("<" 도 바꿔서 화면 script 안에 넣어도 안전하게) */
    private static String js(String s) {
        if (s == null) return "\"\"";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '<' -> sb.append("\\u003c");
                case '>' -> sb.append("\\u003e");
                case '&' -> sb.append("\\u0026");
                default -> { if (c < 0x20) sb.append(' '); else sb.append(c); }
            }
        }
        return sb.append('"').toString();
    }

    private static String num(java.math.BigDecimal v) { return v == null ? "null" : v.stripTrailingZeros().toPlainString(); }

    /** 방금 올린 캡처의 OCR 결과 (FastAPI) */
    public BodyCompDto ocrResult(String memberId) { return null; }

    // ---------- 식단 ----------
    /** 오늘 식단, 끼니별로 묶어서 (meal_log) */
    public List<MealDto> mealsToday(String memberId) {
        if (memberId == null) return List.of();
        List<MealLog> logs = mealLogs.findByMember_MemberIdAndLogDateOrderByLogIdAsc(memberId, LocalDate.now());
        Map<String, List<MealLog>> byType = new LinkedHashMap<>();
        for (String t : MEAL_NAMES.keySet()) byType.put(t, new ArrayList<>());   // 아침 → 점심 → 저녁 → 간식 순서
        for (MealLog l : logs) byType.computeIfAbsent(l.getMealType(), k -> new ArrayList<>()).add(l);

        List<MealDto> out = new ArrayList<>();
        for (Map.Entry<String, List<MealLog>> e : byType.entrySet()) {
            List<MealLog> list = e.getValue();
            if (list.isEmpty()) continue;
            MealDto d = new MealDto();
            d.mealType = MEAL_NAMES.getOrDefault(e.getKey(), e.getKey());
            d.foods = list.stream().map(MealLog::getFoodName).collect(Collectors.joining(", "));
            d.kcal = (int) Math.round(list.stream()
                    .filter(l -> l.getCalories() != null)
                    .mapToDouble(l -> l.getCalories().doubleValue()).sum());
            d.time = list.stream().map(MealLog::getCreatedAt).filter(Objects::nonNull)
                    .map(LocalDateTime::toLocalTime).min(Comparator.naturalOrder()).orElse(null);
            d.source = "PHOTO".equals(list.get(0).getInputMethod()) ? "사진" : "검색";
            // 12/10 오늘 총 영양 도넛용 끼니별 탄단지 합 (NULL은 0으로 셈)
            d.carbsG = sum1(list, MealLog::getCarbs);
            d.proteinG = sum1(list, MealLog::getProtein);
            d.fatG = sum1(list, MealLog::getFat);
            out.add(d);
        }
        return out;
    }

    /** 12/10 끼니 안 음식들의 영양값 합, 소수 첫째 자리 (NULL은 0) */
    private static double sum1(List<MealLog> list, java.util.function.Function<MealLog, ? extends Number> f) {
        double t = list.stream().map(f).filter(Objects::nonNull).mapToDouble(Number::doubleValue).sum();
        return Math.round(t * 10) / 10.0;
    }

    /** 오늘 영양 합계와 하루 목표 (meal_log 합계 + 기초대사량 기반 목표) */
    /**
     * 11/18 오늘 영양: 오늘 meal_log 합계(칼로리·탄수화물·단백질·지방) + 목표.
     * 목표 칼로리는 데일리와 같은 계산(기초대사량 × 활동 계수, 체중 감량 -500 · 탄탄한 몸 -200), 탄단지 목표는 50 : 25 : 25.
     * 체성분이 없어 목표를 못 정하면 null (화면에서 안내 문구)
     */
    public NutritionDto nutritionToday(String memberId) {
        if (memberId == null) return null;
        Integer goal = daily.range(memberId).kcalTarget;
        if (goal == null) return null;
        double kcal = 0, carb = 0, protein = 0, fat = 0;
        for (MealLog l : mealLogs.findByMember_MemberIdAndLogDateOrderByLogIdAsc(memberId, LocalDate.now())) {
            if (l.getCalories() != null) kcal += l.getCalories().doubleValue();
            if (l.getCarbs() != null) carb += l.getCarbs().doubleValue();
            if (l.getProtein() != null) protein += l.getProtein().doubleValue();
            if (l.getFat() != null) fat += l.getFat().doubleValue();
        }
        NutritionDto n = new NutritionDto();
        n.kcal = (int) Math.round(kcal);
        n.carb = (int) Math.round(carb);
        n.protein = (int) Math.round(protein);
        n.fat = (int) Math.round(fat);
        n.kcalGoal = goal;
        n.carbGoal = (int) Math.round(goal * 0.50 / 4);
        n.proteinGoal = (int) Math.round(goal * 0.25 / 4);
        n.fatGoal = (int) Math.round(goal * 0.25 / 9);
        return n;
    }

    /** 방금 올린 음식 사진 분석 결과 (FastAPI → food_db 매칭) */
    public List<FoodDto> foodAnalysis(String memberId) { return List.of(); }

    // ---------- 운동 ----------
    /** 기본 운동 목록 (exercise_db) */
    public List<ExerciseDto> exerciseCatalog() {
        return exerciseDb.findAllByOrderByCategoryAscExerciseNameAsc().stream().map(e -> {
            ExerciseDto d = new ExerciseDto();
            d.id = e.getExerciseId().longValue();
            d.name = e.getExerciseName();
            d.category = e.getCategory();
            d.videoUrl = e.getVideoUrl();
            d.met = e.getMet() == null ? null : e.getMet().doubleValue();
            d.minutes = RecordService.defaultMinutes(e);
            d.bodyPart = e.getBodyPart();
            d.sets = e.getDefaultSets() == null || e.getDefaultSets() <= 0 ? null : e.getDefaultSets().intValue();
            d.reps = e.getDefaultReps() == null || e.getDefaultReps() <= 0 ? null : e.getDefaultReps().intValue();
            d.amount = e.getDefaultSets() != null && e.getDefaultReps() != null
                ? e.getDefaultReps() + "회 × " + e.getDefaultSets() + "세트" : d.minutes + "분";
            return d;
        }).toList();
    }

    /** 오늘 한 운동 (exercise_log) */
    public List<ExerciseDto> exercisesToday(String memberId) {
        if (memberId == null) return List.of();
        return exerciseLogs.findByMember_MemberIdAndLogDateOrderByLogIdAsc(memberId, java.time.LocalDate.now()).stream().map(l -> {
            ExerciseDto d = new ExerciseDto();
            d.id = l.getLogId();
            d.name = l.getExerciseName();
            d.minutes = l.getDurationMin() == null ? null : l.getDurationMin().intValue();
            d.kcal = l.getCaloriesBurned() == null ? null : l.getCaloriesBurned().intValue();
            d.bodyPart = l.getExercise() == null ? null : l.getExercise().getBodyPart();
            // 11/20 세트×횟수 → "4세트 × 12회", 세트만(버티기) → "4세트 · 2분", 그 밖 → "30분"
            if (l.getSets() != null && l.getReps() != null) d.amount = l.getSets() + "세트 × " + l.getReps() + "회";
            else if (l.getSets() != null) d.amount = l.getSets() + "세트" + (d.minutes != null ? " · " + d.minutes + "분" : "");
            else d.amount = d.minutes != null ? d.minutes + "분" : "";
            return d;
        }).toList();
    }

    // ---------- 코칭 (coaching, chatbot_log, member_memory) ----------
    /** 오늘의 코칭 한 줄 (content=본문, note=근거) */
    public CoachItemDto todayCoaching(String memberId) { return null; }

    /** 오늘 계획 */
    public List<CoachItemDto> todayPlan(String memberId) { return List.of(); }

    /** 오늘 대화 (chatbot_log 1줄 = 질문 말풍선 + 답변 말풍선) */
    public List<ChatDto> chatToday(String memberId) {
        if (memberId == null) return List.of();
        LocalDateTime from = LocalDate.now().atStartOfDay();
        List<ChatDto> out = new ArrayList<>();
        List<ChatbotLog> rows = chatLogs.findByMember_MemberIdAndCreatedAtBetweenOrderByChatIdAsc(memberId, from, from.plusDays(1));
        for (int i = 0; i < rows.size(); i++) {
            ChatbotLog c = rows.get(i);
            out.add(userBubble(c));
            ChatDto bot = botBubble(c);
            bot.chatId = c.getChatId();
            // [예]/[아니요] 확인 항목: 눌러서 결과가 남은 것은 계속 보여 주고, 아직 안 누른 것은 가장 최근 대화에서만 버튼을 띄운다
            boolean latest = i == rows.size() - 1;
            for (ChatActionDto a : ChatActionDto.parse(c.getActions())) {
                if (!a.isPending() || latest) bot.actions.add(a);
            }
            out.add(bot);
        }
        return out;
    }

    /** 마지막 대화 1건 (코치 답변 말풍선) */
    public ChatDto lastChat(String memberId) {
        if (memberId == null) return null;
        return chatLogs.findFirstByMember_MemberIdOrderByChatIdDesc(memberId).map(this::botBubble).orElse(null);
    }

    private ChatDto userBubble(ChatbotLog c) {
        ChatDto d = new ChatDto();
        d.sender = "USER";
        d.content = c.getQuestion();
        d.createdAt = c.getCreatedAt();
        return d;
    }

    private ChatDto botBubble(ChatbotLog c) {
        ChatDto d = new ChatDto();
        d.sender = "BOT";
        d.content = c.getAnswer();
        d.createdAt = c.getCreatedAt();
        if ("CONSULT".equals(c.getSafetyLevel())) d.warning = "몸 상태나 약과 관련된 내용은 의사·약사와 상담해 주세요";
        return d;
    }

    /** 코치가 기억하는 것 (member_memory, 못 먹는 음식) */
    public List<CoachItemDto> coachMemory(String memberId) { return List.of(); }

    /** 평소 루틴 (group=식단: tag=아침…, group=운동) */
    public List<CoachItemDto> routine(String memberId) { return List.of(); }

    /** 보완 추천 (group=식단/운동) */
    public List<CoachItemDto> suggestions(String memberId) { return List.of(); }

    /** 기본 추천 식단·운동 (group=식단/운동) */
    public List<CoachItemDto> basicPlan(String memberId) { return List.of(); }

    /** 약 복용 중 코치가 참고한 정보 (drug_db, coaching.drug_notice) */
    public List<CoachItemDto> medicationRefs(String memberId) { return List.of(); }

    // ---------- 리포트 ----------
    /** 목표 체크 */
    public List<CoachItemDto> goalChecks(String memberId) { return List.of(); }

    /** 목표 기간 대화 요약 */
    public List<CoachItemDto> chatSummary(String memberId) { return List.of(); }

    // ---------- 고객센터 (customer_inquiry) ----------
    /** 내 문의 목록, 최신순 (본인이 쓴 문의만) */
    public List<InquiryDto> myInquiries(String memberId) {
        if (memberId == null) return List.of();
        return inquiries.findByMember_MemberIdOrderByCreatedAtDesc(memberId).stream().map(this::toDto).toList();
    }

    /** 전체 문의 목록, 최신순 (관리자 화면용) */
    public List<InquiryDto> allInquiries() {
        return inquiries.findAllByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    /** 문의 1건. 없으면 null (본인 확인은 SupportController에서) */
    public InquiryDto inquiry(Long id) {
        if (id == null) return null;
        return inquiries.findByInquiryId(id).map(this::toDto).orElse(null);
    }

    /**
     * 엔티티 → 화면용 DTO.
     * DB 상태값 WAITING/ANSWERED 를 화면이 쓰는 WAIT/DONE 으로 바꿔 담는다 (InquiryDto.done()이 DONE을 확인)
     */
    private InquiryDto toDto(CustomerInquiry q) {
        InquiryDto d = new InquiryDto();
        d.id = q.getInquiryId();
        d.category = q.getCategory();
        d.title = q.getTitle();
        d.content = q.getContent();
        d.memberId = q.getMember() == null ? null : q.getMember().getMemberId();
        d.createdAt = q.getCreatedAt();
        d.status = "ANSWERED".equals(q.getStatus()) ? "DONE" : "WAIT";
        d.answer = q.getAnswer();
        d.adminId = q.getAnsweredBy() == null ? null : q.getAnsweredBy().getMemberId();
        d.answeredAt = q.getAnsweredAt();
        return d;
    }

    // ---------- 홈 ----------
    /** 홈 화면 묶음 */
    public HomeDto home(String memberId) {
        HomeDto h = new HomeDto();
        h.member = member(memberId);
        h.goal = goal(memberId);
        List<BodyCompDto> body = bodyHistory(memberId);
        h.lastBody = body.isEmpty() ? null : body.get(0);
        h.prevBody = body.size() < 2 ? null : body.get(1);
        h.firstBody = body.size() < 2 ? null : body.get(body.size() - 1);   // 가장 오래된 측정 (최신순 목록의 마지막)
        h.lastReal = body.stream().filter(x -> !x.copied()).findFirst().orElse(null);   // 7일 알림 기준
        h.nutrition = nutritionToday(memberId);
        h.mealList = mealsToday(memberId);
        h.mealsToday = h.mealList.size();
        h.mealKcalToday = h.mealList.stream().mapToInt(m -> m.kcal == null ? 0 : m.kcal).sum();
        h.exerciseList = exercisesToday(memberId);
        h.exerciseMinToday = h.exerciseList.stream()
                .mapToInt(e -> e.minutes == null ? 0 : e.minutes).sum();
        h.todayCoaching = todayCoaching(memberId);
        h.lastChat = lastChat(memberId);
        h.todayPlan = todayPlan(memberId);
        return h;
    }
}
