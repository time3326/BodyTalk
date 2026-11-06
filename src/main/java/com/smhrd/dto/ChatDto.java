package com.smhrd.dto;

import java.time.LocalDateTime;

/** 코치 대화 1건 (DB: chatbot_log) */
public class ChatDto {
    public String sender;            // BOT / USER
    public String content;
    public String source;            // 근거 표시 (봇 답변)
    public String warning;           // 안전 안내 (봇 답변)
    public LocalDateTime createdAt;

    public boolean bot() { return "BOT".equals(sender); }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getSender() { return sender; }
    public String getContent() { return content; }
    public String getSource() { return source; }
    public String getWarning() { return warning; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
