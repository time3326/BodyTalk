package com.smhrd.dto;

import java.util.ArrayList;
import java.util.List;

/** AI 서버 POST /chat 응답 (FastAPI ChatResponse: answer, sources) */
public class AiChatDto {
    public String answer;
    public List<String> sources = new ArrayList<>();   // 근거로 쓴 자료 ID (화면에는 안 보여 줌)
}
