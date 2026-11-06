package com.smhrd.dto;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 목표 (DB: member_goal) */
public class GoalDto {
    public String goalType;          // 다이어트 / 벌크업 / 식단 관리
    public Double startWeight;
    public Double targetWeight;
    public LocalDate startDate;
    public LocalDate targetDate;
    public String goalStatus;
    public Double currentWeight;     // 최근 body_composition.weight
    public LocalDate expectedDate;   // 현재 속도로 계산한 예상 도달일 (백엔드 계산)
    public Double weeklyPace;        // 최근 주당 변화량 kg

    public int totalWeeks() {
        if (startDate == null || targetDate == null) return 0;
        return (int) Math.max(1, Math.round(ChronoUnit.DAYS.between(startDate, targetDate) / 7.0));
    }
    public int currentWeek() {
        if (startDate == null) return 0;
        long w = ChronoUnit.DAYS.between(startDate, LocalDate.now()) / 7 + 1;
        return (int) Math.max(1, Math.min(w, totalWeeks()));
    }
    public Integer progressPercent() {
        if (startWeight == null || targetWeight == null || currentWeight == null) return null;
        double total = startWeight - targetWeight;
        if (total == 0) return 0;
        double p = (startWeight - currentWeight) / total;
        return (int) Math.round(Math.max(0, Math.min(1, p)) * 100);
    }
    public Double remaining() {
        if (currentWeight == null || targetWeight == null) return null;
        return Math.round(Math.abs(currentWeight - targetWeight) * 10) / 10.0;
    }
    public boolean late() {
        return expectedDate != null && targetDate != null && expectedDate.isAfter(targetDate);
    }

    // ---- JSP 화면(EL)이 값을 읽을 수 있게 만든 getter. 필드를 추가하면 여기도 추가 ----
    public String getGoalType() { return goalType; }
    public Double getStartWeight() { return startWeight; }
    public Double getTargetWeight() { return targetWeight; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getTargetDate() { return targetDate; }
    public String getGoalStatus() { return goalStatus; }
    public Double getCurrentWeight() { return currentWeight; }
    public LocalDate getExpectedDate() { return expectedDate; }
    public Double getWeeklyPace() { return weeklyPace; }
}
