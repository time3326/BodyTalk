package com.smhrd.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 코치 대화 1건 (DB: chatbot_log) */
public class ChatDto {
    public Long chatId;              // chatbot_log 번호 (확인 버튼이 어느 대화의 버튼인지 알려 줌)
    public String sender;            // BOT / USER
    public String content;
    public String source;            // 근거 표시 (봇 답변)
    public String warning;           // 안전 안내 (봇 답변)
    public LocalDateTime createdAt;
    public List<ChatActionDto> actions = new ArrayList<>();   // 봇 답변 아래 [예]/[아니요] 확인 항목 (누르기 전 것은 가장 최근 대화에만)

    public boolean bot() { return "BOT".equals(sender); }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public Long getChatId() { return chatId; }
    public List<ChatActionDto> getActions() { return actions; }
    public String getSender() { return sender; }
    public String getContent() { return content; }
    public String getSource() { return source; }
    public String getWarning() { return warning; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
