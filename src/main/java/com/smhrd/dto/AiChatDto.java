package com.smhrd.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

/** AI 서버 POST /chat 응답 (FastAPI ChatResponse: answer, sources, safety_level, actions). 모르는 필드는 무시한다 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiChatDto {
    public String answer;
    public List<String> sources = new ArrayList<>();   // 근거로 쓴 자료 ID (화면에는 안 보여 줌)

    @JsonProperty("safety_level")
    public String safetyLevel;                          // NORMAL / CONSULT

    /** "못 먹는 음식으로 저장하고 다시 추천할까요?" 같은 [예]/[아니요] 확인 항목 (없으면 빈 목록) */
    public List<ChatActionDto> actions = new ArrayList<>();
}
