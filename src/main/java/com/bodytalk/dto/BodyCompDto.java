package com.bodytalk.dto;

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

    public long daysAgo() { return inputDate == null ? 0 : ChronoUnit.DAYS.between(inputDate, LocalDate.now()); }
    public boolean expired() { return inputDate != null && daysAgo() >= 7; }
}
