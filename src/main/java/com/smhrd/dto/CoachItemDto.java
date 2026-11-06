package com.smhrd.dto;

/**
 * 코칭 항목 1줄.
 * 오늘 계획, 보완 추천(유지/줄이기/추가), 기본 추천 식단·운동, 코치가 기억하는 것, 리포트 요약에 함께 쓴다.
 */
public class CoachItemDto {
    public Long id;
    public String group;             // 식단 / 운동 / 못 먹는 음식 …
    public String tag;               // 유지 / 줄이기 / 추가 / 예정 / 완료 / 아침 / 월 …
    public String content;
    public String note;              // 오른쪽 작은 글씨
    public String videoUrl;

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public Long getId() { return id; }
    public String getGroup() { return group; }
    public String getTag() { return tag; }
    public String getContent() { return content; }
    public String getNote() { return note; }
    public String getVideoUrl() { return videoUrl; }
}
