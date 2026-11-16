package com.smhrd.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 체성분 1회 측정 (DB: body_composition) */
public class BodyCompDto {
    public LocalDate inputDate;
    public Double weight;
    public Double skeletalMuscle;
    public Double bodyFatMass;
    public Double bodyFatRate;
    public Double bmi;
    public Integer bmr;
    public String inputMethod;       // MANUAL / OCR / COPY(최근 값 불러오기로 저장)

    public long daysAgo() { return inputDate == null ? 0 : ChronoUnit.DAYS.between(inputDate, LocalDate.now()); }
    public boolean expired() { return inputDate != null && daysAgo() >= 7; }
    /** 오늘 날짜로 들어온 기록인지 (홈 추천의 조건) */
    public boolean measuredToday() { return inputDate != null && daysAgo() == 0; }
    /** '최근 값 불러오기'로 저장한 기록인지 (직접 측정한 게 아님) */
    public boolean copied() { return "COPY".equals(inputMethod); }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public LocalDate getInputDate() { return inputDate; }
    public Double getWeight() { return weight; }
    public Double getSkeletalMuscle() { return skeletalMuscle; }
    public Double getBodyFatMass() { return bodyFatMass; }
    public Double getBodyFatRate() { return bodyFatRate; }
    public Double getBmi() { return bmi; }
    public Integer getBmr() { return bmr; }
    public String getInputMethod() { return inputMethod; }
}