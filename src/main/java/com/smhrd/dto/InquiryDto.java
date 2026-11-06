package com.smhrd.dto;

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

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public Long getId() { return id; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getMemberId() { return memberId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getStatus() { return status; }
    public String getAnswer() { return answer; }
    public String getAdminId() { return adminId; }
    public LocalDateTime getAnsweredAt() { return answeredAt; }
}
