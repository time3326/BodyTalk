package com.smhrd.dto;

/** 운동 (기본 운동 목록 또는 exercise_log 1건) */
public class ExerciseDto {
    public Long id;
    public String name;
    public String category;          // 근력 / 유산소 / 맨몸
    public String videoUrl;          // 없으면 영상 버튼 숨김
    public String amount;            // 15회 × 3세트, 30분 …
    public Integer minutes;
    public Integer kcal;
    public Double met;

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getVideoUrl() { return videoUrl; }
    public String getAmount() { return amount; }
    public Integer getMinutes() { return minutes; }
    public Integer getKcal() { return kcal; }
    public Double getMet() { return met; }
}
