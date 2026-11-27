package com.smhrd.service;

import com.smhrd.dto.AiChatDto;
import com.smhrd.dto.ChatActionDto;
import com.smhrd.dto.BodyCompDto;
import com.smhrd.dto.GoalDto;
import com.smhrd.dto.MemberDto;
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
    /** 이전 대화 맥락으로 보낼 오늘 대화 수 (1건 = 질문+답변, FastAPI는 최근 6개 메시지만 씀) */
    private static final int HISTORY_ROWS = 3;

    static final String FALLBACK = "지금은 코치가 답하기 어려워요. 잠시 후 다시 물어봐 주세요.";

    private final AiServerClient ai;
    private final ChatbotLogRepository logs;
    private final MemberRepository members;
    private final PageDataService data;

    public CoachChatService(AiServerClient ai, ChatbotLogRepository logs,
                            MemberRepository members, PageDataService data) {
        this.ai = ai;
        this.logs = logs;
        this.members = members;
        this.data = data;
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

        List<ChatbotLog> today = logs.findByMember_MemberIdAndCreatedAtBetweenOrderByChatIdAsc(memberId, from, to);
        Map<String, Object> req = buildRequest(memberId, question, today, topic);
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
    private Map<String, Object> buildRequest(String memberId, String question, List<ChatbotLog> today, String topic) {
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("message", question);
        if ("meal".equals(topic) || "ex".equals(topic)) req.put("topic", topic);   // FastAPI chat_actions가 '식단/운동 다시 추천' 대화로 알아듣는 데 씀

        List<Map<String, String>> history = new ArrayList<>();
        int start = Math.max(0, today.size() - HISTORY_ROWS);
        for (ChatbotLog c : today.subList(start, today.size())) {
            history.add(Map.of("role", "user", "content", c.getQuestion()));
            history.add(Map.of("role", "assistant", "content", c.getAnswer()));
        }
        req.put("history", history);

        MemberDto m = data.member(memberId);
        Map<String, Object> member = new LinkedHashMap<>();
        if (m != null) {
            member.put("nickname", m.nickname);   // 코치가 "OO님"이라고 부르려고 (아이디는 보내지 않음)
            member.put("gender", m.gender);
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
        req.put("goal", goalLabel(data.goal(memberId)));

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
        }
        req.put("body", body);

        req.put("avoid_foods", data.avoidFoods(memberId));
        req.put("avoid_exercises", data.avoidExercises(memberId));
        req.put("today_avoid_foods", data.todayAvoidFoods(memberId));         // 오늘만 제외한 것 (이미 말한 항목에 버튼을 또 띄우지 않으려고)
        req.put("today_avoid_exercises", data.todayAvoidExercises(memberId));
        req.put("exercise_place", data.exercisePlace(memberId));              // 집/야외/헬스장/모두
        return req;
    }

    /** RecommendService.goalLabel과 같은 기준 */
    private static String goalLabel(GoalDto g) {
        return g != null && "체중 감량".equals(g.goalType) ? "감량" : "유지";
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) map.put(key, value);
    }
}
