package com.smhrd.service;

import com.smhrd.dto.AiRecommendDto;
import com.smhrd.dto.ChatActionDto;
import com.smhrd.entity.ChatbotLog;
import com.smhrd.repository.ChatbotLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 코치 챗봇의 [예]/[아니요] 확인 버튼 처리.
 *  [예] → 기존 저장 기능 호출(RecordService) → 오늘의 추천 다시 만들기(CoachingService.recommendAndSave)
 *  [아니요] → 아무것도 저장하지 않음
 * 결과 문장과 버튼 상태(예/아니요)는 chatbot_log.actions 에 저장해서, 새로고침해도 버튼이 다시 안 뜨고 결과가 보이게 한다.
 * 다시 추천은 10~30초 걸리고 AI 비용이 드니 트랜잭션 밖에서 실행한다 (저장은 repository.save 한 번씩).
 */
@Service
public class CoachActionService {

    private static final Logger log = LoggerFactory.getLogger(CoachActionService.class);

    private final ChatbotLogRepository logs;
    private final RecordService record;
    private final CoachingService coaching;

    /** 같은 버튼을 두 번 눌러도(더블클릭·새로고침) 한 번만 처리하려고, 처리 중인 버튼을 기억 */
    private final Set<String> running = ConcurrentHashMap.newKeySet();

    public CoachActionService(ChatbotLogRepository logs, RecordService record, CoachingService coaching) {
        this.logs = logs;
        this.record = record;
        this.coaching = coaching;
    }

    /**
     * 버튼 처리. 내 대화가 아니거나, 이미 누른 버튼이거나, 처리 중이면 아무것도 하지 않는다.
     * 11/27 추천을 다시 만들었으면 홈에서 열 탭(meal / ex)을 돌려주고(컨트롤러가 바로 홈으로 보냄), 아니면 null (챗봇 화면에 결과 문장이 보임)
     */
    public String decide(String memberId, Long chatId, int idx, boolean yes) {
        if (memberId == null || chatId == null) return null;
        ChatbotLog row = logs.findByChatIdAndMember_MemberId(chatId, memberId).orElse(null);
        if (row == null) return null;
        List<ChatActionDto> list = ChatActionDto.parse(row.getActions());
        if (idx < 0 || idx >= list.size()) return null;
        ChatActionDto a = list.get(idx);
        if (!a.isPending()) return null;

        String key = chatId + ":" + idx;
        if (!running.add(key)) return null;
        try {
            String status = yes ? ChatActionDto.YES : ChatActionDto.NO;
            String result = yes ? apply(memberId, a.type, a.value) : declined(memberId, a);
            save(memberId, chatId, idx, status, result);
            return result != null && result.contains("다시 만들었어요") ? partOf(a.type) : null;
        } catch (RuntimeException e) {
            log.error("AI 코치 확인 버튼 처리 실패: {}", e.toString());
            save(memberId, chatId, idx, ChatActionDto.YES, "처리하지 못했어요. 잠시 뒤 오른쪽 칸에서 직접 저장해 주세요");
            return null;
        } finally {
            running.remove(key);
        }
    }

    /** [아니요] 처리: 영구 저장 확인이면 오늘만 빼기로 바꿔 실행, 나머지는 아무것도 안 함 */
    private String declined(String memberId, ChatActionDto a) {
        // 11/27 못 먹는 음식·못 하는 운동 저장을 [아니요] 하면: 저장은 안 하고 오늘 추천에서만 뺀 뒤 그 부분만 다시 추천
        if ("ADD_AVOID_FOOD".equals(a.type)) return apply(memberId, "TODAY_AVOID_FOOD", a.value);
        if ("ADD_AVOID_EXERCISE".equals(a.type)) return apply(memberId, "TODAY_AVOID_EXERCISE", a.value);
        if ("REMOVE_AVOID_EXERCISE".equals(a.type)) return "그대로 둘게요. 못 하는 운동 목록은 바뀌지 않았어요";
        return a.type != null && a.type.startsWith("TODAY_") ? "그대로 둘게요. 오늘 추천은 바뀌지 않았어요" : "저장하지 않았어요";
    }

    /** 처리 도중 다른 버튼 상태가 바뀌었을 수 있어서, 저장 직전에 대화를 다시 읽어 이 버튼 하나만 바꾼다 */
    private void save(String memberId, Long chatId, int idx, String status, String result) {
        ChatbotLog row = logs.findByChatIdAndMember_MemberId(chatId, memberId).orElse(null);
        if (row == null) return;
        List<ChatActionDto> list = ChatActionDto.parse(row.getActions());
        if (idx < 0 || idx >= list.size()) return;
        list.get(idx).status = status;
        list.get(idx).result = result;
        row.setActions(ChatActionDto.toJson(list));
        logs.save(row);
    }

    /** [예]: 저장 → 다시 추천. 화면에 보여 줄 결과 문장을 돌려준다 */
    private String apply(String memberId, String type, String value) {
        String v = value == null ? "" : value.trim();
        String shown = String.join(", ", splitNames(v));   // 11/27 여러 개를 쉼표로 묶어 보냄 (예: 파프리카,대구구이,샐러드)
        String err;
        String saved;
        switch (type) {
            case "ADD_AVOID_FOOD":
                err = record.addPreference(memberId, "AVOID_FOOD", v, false);
                saved = "‘" + shown + "’을(를) 못 먹는 음식으로 저장했어요. ";
                break;
            case "ADD_AVOID_EXERCISE":
                err = record.addPreference(memberId, "AVOID_EXERCISE", v, false);
                saved = "‘" + shown + "’을(를) 못 하는 운동으로 저장했어요. ";
                break;
            case "REMOVE_AVOID_EXERCISE": {   // 12/10 "이제 할 수 있어" → 못 하는 운동 목록에서 지우고 운동만 다시 추천
                for (String n : splitNames(v)) record.removePreference(memberId, "AVOID_EXERCISE", n, false);
                err = null;
                saved = "‘" + shown + "’을(를) 못 하는 운동에서 뺐어요. ";
                break;
            }
            case "SET_PLACE":
                err = record.setExercisePlace(memberId, v, false);
                saved = "운동 장소를 ‘" + shown + "’(으)로 저장했어요. ";
                break;
            case "TODAY_AVOID_FOOD":
                err = record.addTodayAvoid(memberId, RecordService.TODAY_NO_FOOD, splitNames(v));
                saved = "오늘만 ‘" + shown + "’을(를) 빼기로 했어요. ";
                break;
            case "TODAY_AVOID_EXERCISE":
                err = record.addTodayAvoid(memberId, RecordService.TODAY_NO_EXERCISE, splitNames(v));
                saved = "오늘만 ‘" + shown + "’을(를) 빼기로 했어요. ";
                break;
            case "TODAY_CHANGE_MEAL": {
                AiRecommendDto rec = coaching.today(memberId);
                List<String> names = foodNamesOf(rec, v);
                if (names.isEmpty()) return "오늘 받은 추천이 아직 없어서 바꿀 게 없어요. 체성분을 입력하면 추천이 만들어져요";
                err = record.addTodayAvoid(memberId, RecordService.TODAY_NO_FOOD, names);
                saved = "지금 추천된 " + (v.isEmpty() ? "" : v + " ") + "음식을 오늘만 빼기로 했어요. ";
                break;
            }
            case "TODAY_CHANGE_EXERCISE": {
                AiRecommendDto rec = coaching.today(memberId);
                List<String> names = exerciseNamesOf(rec);
                if (names.isEmpty()) return "오늘 받은 추천이 아직 없어서 바꿀 게 없어요. 체성분을 입력하면 추천이 만들어져요";
                err = record.addTodayAvoid(memberId, RecordService.TODAY_NO_EXERCISE, names);
                saved = "지금 추천된 운동을 오늘만 빼기로 했어요. ";
                break;
            }
            default:
                return "처리할 수 없는 요청이에요";
        }
        if (err != null) return err;

        try {
            String part = partOf(type);   // 11/27 음식 이야기면 식단만, 운동 이야기면 운동만 다시 만든다
            if (isByName(type)) coaching.replaceAndSave(memberId, part, splitNames(v));   // 11/27 이름을 말해 뺀 경우: 그 자리만 바꾸고 나머지는 그대로
            else coaching.recommendAndSave(memberId, part);   // 이름 없이 "다른 걸로" / 운동 장소 변경: 그 부분을 통째로 다시 (홈 화면에 반영)
            String what = CoachingService.PART_MEAL.equals(part) ? "식단을" : CoachingService.PART_EX.equals(part) ? "운동을" : "추천을";
            return saved + "오늘의 " + what + " 다시 만들었어요. 홈에서 확인해 보세요";
        } catch (IllegalStateException | AiServerException e) {   // 예: "오늘 체성분을 먼저 입력해 주세요"
            return saved + "다만 추천은 만들지 못했어요: " + e.getMessage();
        }
    }

    /** 이름을 말해서 뺀 확인 항목인지 (음식·운동 저장 / 오늘만 빼기) */
    private static boolean isByName(String type) {
        return "ADD_AVOID_FOOD".equals(type) || "ADD_AVOID_EXERCISE".equals(type)
                || "TODAY_AVOID_FOOD".equals(type) || "TODAY_AVOID_EXERCISE".equals(type);
    }

    /** "a,b,c" → [a, b, c] (공백 제거, 중복 제거) */
    private static List<String> splitNames(String v) {
        List<String> out = new ArrayList<>();
        if (v == null) return out;
        for (String p : v.split("[,，]")) {
            String n = p.trim();
            if (!n.isEmpty() && !out.contains(n)) out.add(n);
        }
        return out;
    }

    /** 11/27 확인 항목 type → 다시 만들 부분 (식단 meal / 운동 ex) */
    private static String partOf(String type) {
        switch (type) {
            case "ADD_AVOID_FOOD": case "TODAY_AVOID_FOOD": case "TODAY_CHANGE_MEAL": return CoachingService.PART_MEAL;
            case "ADD_AVOID_EXERCISE": case "TODAY_AVOID_EXERCISE": case "TODAY_CHANGE_EXERCISE": case "SET_PLACE": case "REMOVE_AVOID_EXERCISE": return CoachingService.PART_EX;
            default: return "all";
        }
    }

    /**
     * 11/27 홈 [식단/운동 다시 추천 받기] → 챗봇 [그냥 다른 걸로]: 지금 추천된 음식(또는 운동)을 오늘만 빼고 그 부분만 다시 만든다.
     * 문제가 있으면 화면에 보여 줄 문장, 성공하면 null
     */
    public String changeToday(String memberId, String part) {
        AiRecommendDto rec = coaching.today(memberId);
        if (rec != null) {
            String err = CoachingService.PART_EX.equals(part)
                    ? record.addTodayAvoid(memberId, RecordService.TODAY_NO_EXERCISE, exerciseNamesOf(rec))
                    : record.addTodayAvoid(memberId, RecordService.TODAY_NO_FOOD, foodNamesOf(rec, ""));
            if (err != null) return err;
        }
        try {
            coaching.recommendAndSave(memberId, part);
            return null;
        } catch (IllegalStateException | AiServerException e) {
            return e.getMessage();
        }
    }

    /** 오늘 추천의 음식 이름들 (meal이 아침·점심·저녁·간식이면 그 끼니만) */
    private static List<String> foodNamesOf(AiRecommendDto rec, String meal) {
        List<String> out = new ArrayList<>();
        if (rec == null || rec.meals == null) return out;
        for (AiRecommendDto.Meal m : rec.meals) {
            if (!meal.isEmpty() && !meal.equals(m.type)) continue;
            if (m.foodNames != null) for (String n : m.foodNames) if (n != null && !n.isBlank() && !out.contains(n)) out.add(n);
        }
        return out;
    }

    private static List<String> exerciseNamesOf(AiRecommendDto rec) {
        List<String> out = new ArrayList<>();
        if (rec == null || rec.exercises == null) return out;
        for (AiRecommendDto.Exercise e : rec.exercises) {
            if (e.exerciseName != null && !e.exerciseName.isBlank() && !out.contains(e.exerciseName)) out.add(e.exerciseName);
        }
        return out;
    }
}
