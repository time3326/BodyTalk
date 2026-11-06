package com.bodytalk.dto;

import java.time.LocalDateTime;

/** 코치 대화 1건 (DB: chatbot_log) */
public class ChatDto {
    public String sender;            // BOT / USER
    public String content;
    public String source;            // 근거 표시 (봇 답변)
    public String warning;           // 안전 안내 (봇 답변)
    public LocalDateTime createdAt;

    public boolean bot() { return "BOT".equals(sender); }
}
