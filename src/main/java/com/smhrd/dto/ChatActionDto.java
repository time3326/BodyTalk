package com.smhrd.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.json.JsonMapper;   // ← CoachingService가 import한 ObjectMapper(tools.jackson)와 같은 계열

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 챗봇 답변 아래에 띄우는 [예]/[아니요] 확인 항목 1개.
 *  - AI 서버 /chat 응답의 actions 에서 오고 (type, value, scope, message)
 *  - 화면에 띄우기 전에 chatbot_log.actions 에 JSON 배열로 저장한다 (status, result 가 더해짐)
 *  - 그래서 새로고침해도 버튼이 다시 안 뜨고, 눌렀으면 결과 문장이 보인다.
 * 화면(JSP)은 getter 로 읽는다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatActionDto {

    public static final String PENDING = "PENDING";   // 아직 안 누름 (버튼 보임)
    public static final String YES = "YES";           // 예 (저장·다시 추천 처리함)
    public static final String NO = "NO";             // 아니요

    /** 스프링이 처리할 수 있는 type (AI 서버가 이상한 값을 보내면 버린다) */
    public static final Set<String> TYPES = Set.of("ADD_AVOID_FOOD", "ADD_AVOID_EXERCISE", "SET_PLACE",
            "TODAY_AVOID_FOOD", "TODAY_AVOID_EXERCISE", "TODAY_CHANGE_MEAL", "TODAY_CHANGE_EXERCISE",
            "REMOVE_AVOID_EXERCISE");   // 12/10 "이제 할 수 있어" → 못 하는 운동에서 지우기
    private static final Set<String> PLACES = Set.of("집", "야외", "헬스장", "모두");
    private static final Set<String> MEALS = Set.of("", "아침", "점심", "저녁", "간식");
    private static final int MAX_ACTIONS = 2;
    private static final int MAX_NAMES = 10;        // 한 항목에 담을 수 있는 이름 개수
    private static final int MAX_VALUE_LEN = 100;   // 쉼표로 이은 value 전체 길이

    public String type;
    public String value = "";
    public String scope;
    public String message;
    public String status = PENDING;
    public String result;        // 눌린 뒤 화면에 보여 줄 결과 문장
    public int idx;              // 저장된 목록에서의 순서 (버튼이 어떤 항목인지 알려 줌). 읽을 때마다 다시 매김

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter ----
    public String getType() { return type; }
    public String getValue() { return value; }
    public String getScope() { return scope; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public String getResult() { return result; }
    public int getIdx() { return idx; }
    @JsonIgnore public boolean isPending() { return PENDING.equals(status); }
    @JsonIgnore public boolean isYes() { return YES.equals(status); }

    // ================= JSON 저장·읽기 =================
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /** chatbot_log.actions(JSON 배열) → 목록. 비었거나 읽을 수 없으면 빈 목록 */
    public static List<ChatActionDto> parse(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            ChatActionDto[] arr = MAPPER.readValue(json, ChatActionDto[].class);
            List<ChatActionDto> list = new ArrayList<>(Arrays.asList(arr));
            for (int i = 0; i < list.size(); i++) list.get(i).idx = i;
            return list;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 목록 → chatbot_log.actions 에 저장할 JSON. 비었으면 null */
    public static String toJson(List<ChatActionDto> list) {
        if (list == null || list.isEmpty()) return null;
        try {
            return MAPPER.writeValueAsString(list);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * "브로콜리, 낙지회" / "브로콜리，낙지회" → "브로콜리,낙지회"
     * 이름마다 앞뒤 공백을 지우고, 빈 이름과 중복 이름을 버린다. 이름이 하나도 없으면 빈 문자열.
     */
    private static String normalizeNames(String v) {
        if (v == null) return "";
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (String n : v.replace('，', ',').split(",")) {
            String t = n.trim();
            if (!t.isEmpty()) names.add(t);
        }
        return String.join(",", names);
    }

    /**
     * AI 서버가 보낸 actions 를 한 번 더 검사해서 저장할 수 있는 것만 남긴다 (모두 PENDING 으로 시작).
     * 모르는 type, 장소·끼니가 정해진 값이 아닌 것, 너무 긴 글자는 버린다.
     * 회피 음식/운동은 이름이 여러 개여도 되고 (쉼표로 이어서 보낸다), 정리해서 저장한다.
     */
    public static List<ChatActionDto> sanitize(List<ChatActionDto> in) {
        List<ChatActionDto> out = new ArrayList<>();
        if (in == null) return out;
        for (ChatActionDto a : in) {
            if (a == null || a.type == null || !TYPES.contains(a.type)) continue;
            String v = a.value == null ? "" : a.value.trim();
            if (a.message == null || a.message.isBlank() || a.message.length() > 400) continue;
            boolean ok;
            switch (a.type) {
                case "SET_PLACE": ok = PLACES.contains(v); break;
                case "TODAY_CHANGE_MEAL": ok = MEALS.contains(v); break;
                case "TODAY_CHANGE_EXERCISE": ok = v.isEmpty(); break;
                default: // ADD_AVOID_FOOD, ADD_AVOID_EXERCISE, TODAY_AVOID_FOOD, TODAY_AVOID_EXERCISE, REMOVE_AVOID_EXERCISE
                    v = normalizeNames(v);
                    ok = !v.isEmpty() && v.length() <= MAX_VALUE_LEN && v.split(",").length <= MAX_NAMES;
                    break;
            }
            if (!ok) continue;
            ChatActionDto c = new ChatActionDto();
            c.type = a.type;
            c.value = v;
            c.scope = a.scope;
            c.message = a.message.trim();
            c.status = PENDING;
            out.add(c);
            if (out.size() >= MAX_ACTIONS) break;
        }
        return out;
    }
}