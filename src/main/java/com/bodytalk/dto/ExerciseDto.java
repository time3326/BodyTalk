package com.bodytalk.dto;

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
}
