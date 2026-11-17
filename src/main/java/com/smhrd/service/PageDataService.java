package com.smhrd.service;

import com.smhrd.dto.*;
import com.smhrd.entity.BodyComposition;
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
import com.smhrd.repository.ConsentHistoryRepository;
import com.smhrd.repository.CustomerInquiryRepository;
import com.smhrd.repository.ExerciseDbRepository;
import com.smhrd.repository.ExerciseLogRepository;
import com.smhrd.repository.MealLogRepository;
import com.smhrd.repository.MemberGoalRepository;
import com.smhrd.repository.MemberPreferenceRepository;
import com.smhrd.repository.MemberProfileRepository;
import com.smhrd.repository.MemberRepository;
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
        d.targetMuscle = g.getTargetMuscleMass() == null ? null : g.getTargetMuscleMass().doubleValue();
        // 현재 체중·골격근 = 최근 체성분 기록
        bodies.findFirstByMember_MemberIdOrderByInputDateDesc(memberId).ifPresent(b -> {
            d.currentWeight = b.getWeight() == null ? null : b.getWeight().doubleValue();
            d.currentMuscle = b.getSkeletalMuscleMass() == null ? null : b.getSkeletalMuscleMass().doubleValue();
        });
        // TODO: weeklyPace(최근 주당 변화량), expectedDate(예상 도달일)는 계산 규칙 정한 뒤 채우기
        return d;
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
        return d;
    }

    /** 못 먹는 음식 (member_preference, AVOID_FOOD). 없으면 빈 목록. 생활 패턴(member_profile)이 없는 회원도 읽을 수 있게 따로 둠 */
    public List<String> avoidFoods(String memberId) { return prefNames(memberId, "AVOID_FOOD"); }

    /** 못 하는 운동 (member_preference, AVOID_EXERCISE) */
    public List<String> avoidExercises(String memberId) { return prefNames(memberId, "AVOID_EXERCISE"); }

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
            out.add(d);
        }
        return out;
    }

    /** 오늘 영양 합계와 하루 목표 (meal_log 합계 + 기초대사량 기반 목표) */
    public NutritionDto nutritionToday(String memberId) { return null; }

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
            d.amount = d.minutes != null ? d.minutes + "분"
                     : (l.getReps() != null && l.getSets() != null ? l.getReps() + "회 × " + l.getSets() + "세트" : "");
            return d;
        }).toList();
    }

    // ---------- 코칭 (coaching, chatbot_log, member_memory) ----------
    /** 오늘의 코칭 한 줄 (content=본문, note=근거) */
    public CoachItemDto todayCoaching(String memberId) { return null; }

    /** 오늘 계획 */
    public List<CoachItemDto> todayPlan(String memberId) { return List.of(); }

    /** 오늘 대화 (chatbot_log 1줄 = 질문 말풍선 + 답변 말풍선) */
    public List<ChatDto> chatToday(String memberId) { return List.of(); }

    /** 마지막 대화 1건 */
    public ChatDto lastChat(String memberId) { return null; }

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
