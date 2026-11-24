package com.smhrd.dto;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 달성 카드. 실제 체중·체지방률 같은 값은 넣지 않고 변화량만 넣는다.
 * 변화량은 시작일 당일·직전 측정 → 기간 안(종료 후 7일까지) 마지막 측정의 차이. 둘 중 하나라도 없으면 null.
 */
@Getter
public class ChallengeCardDto {
    public Long id;
    public String title;
    public LocalDate startDate;
    public LocalDate endDate;
    public int verifiedDays;
    public int totalDays;
    public List<Boolean> streak = new ArrayList<>();   // 날짜별 인증 여부 (기간 순서)
    public String nickname;
    public String verifyType;          // 11/24 DIET / EXERCISE / BODY → 카드 그림

    public BigDecimal weightChange;
    public BigDecimal fatChange;
    public BigDecimal muscleChange;
    public LocalDate beforeDate;      // 계산에 쓴 측정일
    public LocalDate afterDate;

    public boolean isHasChange() { return weightChange != null; }

    /** 11/24 카드 그림 이름: static/img/gb-{badge}.png */
    public String getBadge() { return "BODY".equals(verifyType) ? "body" : "EXERCISE".equals(verifyType) ? "exercise" : "diet"; }

    /** 줄 수: 14칸씩 한 줄 */
    public int getStreakCols() { return Math.min(14, Math.max(1, streak.size())); }

    public String getWeightText() { return sign(weightChange); }
    public String getFatText() { return sign(fatChange); }
    public String getMuscleText() { return sign(muscleChange); }
    public boolean isMuscleUp() { return muscleChange != null && muscleChange.signum() > 0; }

    /** "−1.4kg" / "+0.2kg" / "0.0kg" */
    private static String sign(BigDecimal v) {
        if (v == null) return "";
        String n = v.abs().setScale(1, java.math.RoundingMode.HALF_UP).toPlainString();
        return (v.signum() > 0 ? "+" : v.signum() < 0 ? "−" : "") + n + "kg";
    }
}
