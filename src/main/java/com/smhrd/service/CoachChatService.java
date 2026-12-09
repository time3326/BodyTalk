package com.smhrd.service;

import com.smhrd.dto.AiChatDto;
import com.smhrd.dto.AiRecommendDto;
import com.smhrd.dto.ChatActionDto;
import com.smhrd.dto.ExerciseDto;
import com.smhrd.dto.MealDto;
import com.smhrd.dto.NutritionDto;
import com.smhrd.dto.BodyCompDto;
import com.smhrd.dto.GoalDto;
import com.smhrd.dto.MemberDto;
import com.smhrd.dto.ProfileDto;
import com.smhrd.entity.ChatbotLog;
import com.smhrd.repository.ChatbotLogRepository;
import com.smhrd.repository.MemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 코치 챗봇: 질문 → AI 서버(/chat, RAG+GPT) → chatbot_log 저장.
 * 오래 걸리는 AI 호출은 트랜잭션 밖에서 하고, 저장은 repository.save 한 번만 한다.
 */
@Service
public class CoachChatService {

    private static final Logger log = LoggerFactory.getLogger(CoachChatService.class);

    /** FastAPI ChatRequest.message 최대 길이 */
    private static final int MAX_MESSAGE = 500;
    /** 이전 대화 맥락: 최근 10건(1건 = 질문+답변), 이 기간(일) 안 대화만. FastAPI는 최근 20개 메시지까지 씀 */
    private static final int HISTORY_DAYS = 7;

    /** 11/28 오늘 먹은 음식·한 운동도 코치에게 보낼지 (false면 오늘의 추천·목표·체성분만 보냄. 질문마다 글이 길어지는 게 부담되면 false) */
    private static final boolean SEND_TODAY_RECORD = true;

    /** 최근 7일 식사·운동 기록, 체성분 변화 기록도 코치에게 보낼지 (false면 오늘 것만. 질문마다 글이 길어지는 게 부담되면 false) */
    private static final boolean SEND_RECENT_RECORD = true;
    private static final int BODY_HISTORY_ROWS = 8;   // 체성분 이력 최대 건수

    static final String FALLBACK = "지금은 코치가 답하기 어려워요. 잠시 후 다시 물어봐 주세요.";

    private final AiServerClient ai;
    private final ChatbotLogRepository logs;
    private final MemberRepository members;
    private final PageDataService data;
    private final CoachingService coachings;   // 11/28 오늘의 추천을 코치에게 알려 주려고
    private final RecommendService recommends; // 최근 7일 식사·운동 기록용

    public CoachChatService(AiServerClient ai, ChatbotLogRepository logs,
                            MemberRepository members, PageDataService data, CoachingService coachings,
                            RecommendService recommends) {
        this.ai = ai;
        this.logs = logs;
        this.members = members;
        this.data = data;
        this.coachings = coachings;
        this.recommends = recommends;
    }

    /** 질문하고 답을 저장 (하루 질문 수 제한 없음). 회원·질문이 비어 있으면 false (저장 안 함) */
    public boolean ask(String memberId, String message) {
        return ask(memberId, message, null);
    }

    /** 11/27 topic = meal / ex (홈 [식단/운동 다시 추천 받기]에서 온 대화). 그 밖의 값·null은 일반 대화 */
    public boolean ask(String memberId, String message, String topic) {
        if (memberId == null || message == null || message.isBlank()) return false;
        String question = message.trim();
        if (question.length() > MAX_MESSAGE) question = question.substring(0, MAX_MESSAGE);

        LocalDateTime from = LocalDate.now().atStartOfDay();
        LocalDateTime to = from.plusDays(1);

        boolean firstToday = logs.countByMember_MemberIdAndCreatedAtBetween(memberId, from, to) == 0;   // 오늘 첫 질문이면 첫 인사

        List<ChatbotLog> recent = new ArrayList<>(
                logs.findTop10ByMember_MemberIdAndCreatedAtAfterOrderByChatIdDesc(
                        memberId, LocalDateTime.now().minusDays(HISTORY_DAYS)));
        Collections.reverse(recent);   // 오래된 것부터
        Map<String, Object> req = buildRequest(memberId, question, recent, topic, firstToday);
        log.info("AI 코치 요청 닉네임 포함 여부: {}", ((Map<?, ?>) req.get("member")).containsKey("nickname"));   // 확인용 로그 (연동 확인 후 지워도 됨)

        String answer;
        String safety = "NORMAL";
        List<ChatActionDto> actions = new ArrayList<>();
        try {
            AiChatDto res = ai.chat(req);
            answer = res.answer == null || res.answer.isBlank() ? FALLBACK : res.answer.trim();
            if ("CONSULT".equals(res.safetyLevel)) safety = "CONSULT";   // AI 서버가 위험 단어를 보고 정함
            // [예]/[아니요] 확인 항목: 스프링이 처리할 수 있는 것만 남기고, 위험 안내(CONSULT) 답변에는 붙이지 않는다
            if (!"CONSULT".equals(safety)) actions = ChatActionDto.sanitize(res.actions);
        } catch (AiServerException e) {
            log.error("AI 코치 답변 실패: {}", e.getMessage());
            answer = FALLBACK;
        }

        ChatbotLog row = new ChatbotLog();
        row.setMember(members.getReferenceById(memberId));
        row.setQuestion(question);
        row.setAnswer(answer);
        row.setSafetyLevel(safety);
        row.setActions(ChatActionDto.toJson(actions));   // 버튼과 버튼 상태(대기·예·아니요)를 대화 기록과 함께 저장
        logs.save(row);
        return true;
    }

    /** AI 서버 /chat 요청 (키 이름은 FastAPI ChatRequest와 같게). 아이디는 보내지 않음 (닉네임은 코치 호칭용으로 보냄) */
    private Map<String, Object> buildRequest(String memberId, String question, List<ChatbotLog> recent,
                                             String topic, boolean firstToday) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("message", question);
        if ("meal".equals(topic) || "ex".equals(topic)) req.put("topic", topic);   // FastAPI chat_actions가 '식단/운동 다시 추천' 대화로 알아듣는 데 씀

        List<Map<String, String>> history = new ArrayList<>();
        for (ChatbotLog c : recent) {
            history.add(Map.of("role", "user", "content", c.getQuestion()));
            history.add(Map.of("role", "assistant", "content", c.getAnswer()));
        }
        req.put("history", history);
        req.put("first_turn", firstToday);   // 하루가 바뀌면 첫 인사를 다시 붙이게 (FastAPI _is_first_turn)

        MemberDto m = data.member(memberId);
        Map<String, Object> member = new LinkedHashMap<>();
        if (m != null) {
            member.put("nickname", m.nickname);   // 코치가 "OO님"이라고 부르려고 (아이디는 보내지 않음)
            member.put("gender", m.gender);
            putIfNotNull(member, "height_cm", m.height);   // 11/28 키(cm)
            if (m.birthDate != null) member.put("age", Period.between(m.birthDate, LocalDate.now()).getYears());
            boolean dietDrug = "DIET_DRUG".equals(m.medicationType) || "OBESITY".equals(m.medicationType);
            // FastAPI가 약 복용자 전용 자료를 열어 주는 기준 (main.py _is_glp1_user). 약 이름은 보내지 않고,
            // 민감정보(복용약) 동의를 한 회원만 보냄
            boolean dietDrugUsing = dietDrug && "USING".equals(m.medicationStatus);
            boolean onMedication = m.sensitiveConsent && (dietDrugUsing || "OTHER".equals(m.medicationType));
            if (dietDrugUsing && m.sensitiveConsent) member.put("on_glp1", true);
            member.put("on_medication", onMedication);   // 약 복용 여부만 (약 이름은 보내지 않음). 복용 안 하면 코치가 "의사와 상의" 말을 안 꺼냄
        }
        req.put("member", member);
        GoalDto goal = data.goal(memberId);
        req.put("goal", goalLabel(goal));
        putIfNotEmpty(req, "goal_detail", goalDetail(goal));
        try {   // 생활 패턴의 코칭 범위: DIET(식단만) / EXERCISE(운동만) / BOTH. 챗봇이 없는 쪽을 물어보면 "생활 패턴이 ○○만이라 없다"고 답하게
            ProfileDto pf = data.profile(memberId);
            putIfNotNull(req, "coaching_scope", pf == null || pf.coachingScope == null || pf.coachingScope.isBlank() ? "BOTH" : pf.coachingScope);
        } catch (RuntimeException e) {
            log.warn("AI 코치: 코칭 범위를 못 읽어 건너뜀: {}", e.getMessage());
        }   // 11/28 목표 종류·시작/현재/목표 값·진행률·예상 도달일

        Map<String, Object> body = new LinkedHashMap<>();
        List<BodyCompDto> bodies = data.bodyHistory(memberId);
        if (!bodies.isEmpty()) {
            BodyCompDto b = bodies.get(0);
            putIfNotNull(body, "weight_kg", b.weight);
            putIfNotNull(body, "skeletal_muscle_kg", b.skeletalMuscle);
            putIfNotNull(body, "body_fat_kg", b.bodyFatMass);
            putIfNotNull(body, "body_fat_rate", b.bodyFatRate);
            putIfNotNull(body, "bmi", b.bmi);
            putIfNotNull(body, "bmr", b.bmr);
            putIfNotNull(body, "measured_date", b.inputDate == null ? null : b.inputDate.toString());   // 11/28 마지막 측정일
        }
        req.put("body", body);

        if (SEND_RECENT_RECORD) {   // 체성분 변화 기록 (최신순, 최대 BODY_HISTORY_ROWS건)
            List<Map<String, Object>> bodyHist = new ArrayList<>();
            for (int i = 0; i < Math.min(bodies.size(), BODY_HISTORY_ROWS); i++) {
                BodyCompDto h = bodies.get(i);
                Map<String, Object> x = new LinkedHashMap<>();
                putIfNotNull(x, "measured_date", h.inputDate == null ? null : h.inputDate.toString());
                putIfNotNull(x, "weight_kg", h.weight);
                putIfNotNull(x, "skeletal_muscle_kg", h.skeletalMuscle);
                putIfNotNull(x, "body_fat_kg", h.bodyFatMass);
                putIfNotNull(x, "body_fat_rate", h.bodyFatRate);
                putIfNotNull(x, "bmi", h.bmi);
                bodyHist.add(x);
            }
            putIfNotEmpty(req, "body_history", bodyHist);
        }

        req.put("avoid_foods", data.avoidFoods(memberId));
        req.put("avoid_exercises", data.avoidExercises(memberId));
        req.put("today_avoid_foods", data.todayAvoidFoods(memberId));         // 오늘만 제외한 것 (이미 말한 항목에 버튼을 또 띄우지 않으려고)
        req.put("today_avoid_exercises", data.todayAvoidExercises(memberId));
        req.put("exercise_place", data.exercisePlace(memberId));              // 집/야외/헬스장/모두
        addMyInfo(req, memberId);
        log.info("AI 코치 요청 항목: {}", req.keySet());   // 확인용 (키 이름만 찍고 값은 안 찍음)
        return req;
    }

    /**
     * 11/28 코치가 내 칼로리·오늘 기록·오늘의 추천을 알고 답하도록 보내는 값 (아이디·약 이름은 안 보냄).
     * 하나를 못 읽어도 대화는 그대로 되게 항목마다 따로 감쌌다.
     *  - target_kcal / protein_target_g : 식단 화면 '오늘 영양'의 하루 목표 (체성분이 없으면 안 보냄)
     *  - today_intake                   : 오늘 먹은 칼로리·탄수화물·단백질·지방
     *  - today_meals / today_exercises  : 오늘 먹은 음식 · 한 운동 (SEND_TODAY_RECORD)
     *  - today_plan                     : 오늘 저장된 추천 식단·운동 (없으면 안 보냄)
     *  - recent_meals / recent_exercises: 최근 7일 식사·운동 기록 (SEND_RECENT_RECORD)
     *  (body_history: 체성분 변화 기록은 buildRequest에서 보냄)
     */
    private void addMyInfo(Map<String, Object> req, String memberId) {
        try {
            NutritionDto n = data.nutritionToday(memberId);
            if (n != null) {
                req.put("target_kcal", n.kcalGoal);
                req.put("protein_target_g", n.proteinGoal);
                Map<String, Object> intake = new LinkedHashMap<>();
                intake.put("kcal", n.kcal);
                intake.put("carb_g", n.carb);
                intake.put("protein_g", n.protein);
                intake.put("fat_g", n.fat);
                req.put("today_intake", intake);
            }
        } catch (RuntimeException e) {
            log.warn("AI 코치: 오늘 영양을 못 읽어 건너뜀: {}", e.getMessage());
        }

        if (SEND_TODAY_RECORD) {
            try {
                List<Map<String, Object>> meals = new ArrayList<>();
                for (MealDto d : data.mealsToday(memberId)) {
                    Map<String, Object> x = new LinkedHashMap<>();
                    x.put("type", d.mealType);
                    x.put("foods", d.foods);
                    putIfNotNull(x, "kcal", d.kcal);
                    meals.add(x);
                }
                req.put("today_meals", meals);   // 비어 있어도 보냄 (코치가 "기록 없음"이라고 답하게)

                List<Map<String, Object>> exs = new ArrayList<>();
                for (ExerciseDto d : data.exercisesToday(memberId)) {
                    Map<String, Object> x = new LinkedHashMap<>();
                    x.put("name", d.name);
                    putIfNotNull(x, "minutes", d.minutes);
                    putIfNotNull(x, "amount", d.amount);
                    putIfNotNull(x, "kcal", d.kcal);
                    exs.add(x);
                }
                req.put("today_exercises", exs);   // 비어 있어도 보냄 (코치가 "기록 없음"이라고 답하게)
            } catch (RuntimeException e) {
                log.warn("AI 코치: 오늘 기록을 못 읽어 건너뜀: {}", e.getMessage());
            }
        }

        try {
            AiRecommendDto plan = coachings.today(memberId);
            if (plan != null) putIfNotEmpty(req, "today_plan", todayPlan(plan));
        } catch (RuntimeException e) {
            log.warn("AI 코치: 오늘의 추천을 못 읽어 건너뜀: {}", e.getMessage());
        }

        if (SEND_RECENT_RECORD) {   // 최근 7일 식사·운동 (/recommend와 같은 형식)
            try {
                req.put("recent_meals", recommends.recentMeals(memberId));   // 비어 있어도 보냄
                req.put("recent_exercises", recommends.recentExercises(memberId));   // 비어 있어도 보냄
            } catch (RuntimeException e) {
                log.warn("AI 코치: 최근 7일 기록을 못 읽어 건너뜀: {}", e.getMessage());
            }
        }
    }

    /** 오늘의 추천 → 코치에게 보낼 모양 (끼니별 음식 이름·칼로리, 운동 이름·시간·세트) */
    private static Map<String, Object> todayPlan(AiRecommendDto plan) {
        Map<String, Object> p = new LinkedHashMap<>();
        List<Map<String, Object>> meals = new ArrayList<>();
        if (plan.meals != null) {
            for (AiRecommendDto.Meal m : plan.meals) {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("type", m.type);
                List<String> names = m.foodNames == null ? new ArrayList<>() : m.foodNames;
                x.put("foods", names);
                putIfNotNull(x, "kcal", m.kcal);
                meals.add(x);
            }
        }
        putIfNotEmpty(p, "meals", meals);

        List<Map<String, Object>> exs = new ArrayList<>();
        if (plan.exercises != null) {
            for (AiRecommendDto.Exercise e : plan.exercises) {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("name", e.exerciseName);
                putIfNotNull(x, "minutes", e.minutes);
                putIfNotNull(x, "sets", e.sets);
                putIfNotNull(x, "reps", e.reps);
                if (e.stretch) x.put("stretch", true);
                exs.add(x);
            }
        }
        putIfNotEmpty(p, "exercises", exs);
        putIfNotNull(p, "total_kcal", plan.totalKcal);
        if (plan.summary != null && !plan.summary.isBlank()) p.put("summary", plan.summary);
        return p;
    }

    /** 목표 → 코치에게 보낼 모양. GoalDto가 화면(홈·리포트)에 쓰는 문구 함수를 그대로 써서 화면과 같은 값이 나간다 */
    private static Map<String, Object> goalDetail(GoalDto g) {
        Map<String, Object> d = new LinkedHashMap<>();
        if (g == null) return d;
        d.put("type", g.goalType);                                   // 체중 감량 / 탄탄한 몸
        d.put("metric", g.muscleGoal() ? "체지방률" : "체중");
        if (g.hasCurrent()) {
            d.put("start", g.startValue());
            d.put("current", g.currentValue());
        }
        d.put("target", g.targetText());
        String remain = g.remainingText();
        if (remain != null && !"—".equals(remain)) d.put("remaining", remain);
        putIfNotNull(d, "progress_percent", g.percent());
        if (g.totalWeeks() > 0) {
            d.put("week", g.currentWeek());
            d.put("total_weeks", g.totalWeeks());
        }
        if (g.targetDate != null) d.put("target_date", g.targetDate.toString());
        if (g.expectedDate != null) d.put("expected_date", g.expectedDate.toString());
        String pace = g.paceText();
        if (pace != null && !pace.isBlank()) d.put("pace", pace);
        String compare = g.periodCompare();
        if (compare != null) d.put("period_compare", compare);
        return d;
    }

    /** 값이 비어 있지 않을 때만 담는다 (null · 빈 목록 · 빈 Map은 건너뜀) */
    private static void putIfNotEmpty(Map<String, Object> map, String key, Object value) {
        if (value == null) return;
        if (value instanceof Map<?, ?> m && m.isEmpty()) return;
        if (value instanceof Collection<?> c && c.isEmpty()) return;
        map.put(key, value);
    }

    /** RecommendService.goalLabel과 같은 기준 */
    private static String goalLabel(GoalDto g) {
        return g != null && "체중 감량".equals(g.goalType) ? "감량" : "유지";
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) map.put(key, value);
    }
}
