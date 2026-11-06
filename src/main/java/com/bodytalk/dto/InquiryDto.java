package com.bodytalk.dto;

import java.time.LocalDateTime;

/** 고객센터 문의 (DB: inquiry 게시판) */
public class InquiryDto {
    public Long id;
    public String category;
    public String title;
    public String content;
    public String memberId;
    public LocalDateTime createdAt;
    public String status;            // WAIT / DONE
    public String answer;
    public String adminId;
    public LocalDateTime answeredAt;

    public boolean done() { return "DONE".equals(status); }
}
