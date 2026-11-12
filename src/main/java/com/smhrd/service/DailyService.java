package com.smhrd.service;

import com.smhrd.dto.DailyDto;
import com.smhrd.dto.DailyDto.Badge;
import com.smhrd.dto.DailyDto.Day;
import com.smhrd.entity.DailyCheck;
import com.smhrd.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 데일리 기록 챌린지: 운영자가 열지 않는 상시 챌린지. 참여하기 없이 모든 회원에게 보인다.
 *  - 오늘 식단·운동·체성분 중 하나라도 기록이 있으면 '오늘 인증하기' 버튼이 열린다
 *  - 버튼을 누르면 daily_check에 1줄 저장 (하루 1번, 오늘 날짜만)
 *  - 하루라도 빠지면 연속은 0부터, 누적은 그대로
 */
@Service
public class DailyService {

    /** 연속 인증 배지 기준 */
    private static final int[] BADGES = {3, 7, 14, 30};

    private static final Map<String, String> MEAL_NAMES = Map.of(
        "BREAKFAST", "아침", "LUNCH", "점심", "DINNER", "저녁", "SNACK", "간식");
    private static final List<String> MEAL_ORDER = List.of("아침", "점심", "저녁", "간식");

    private final DailyCheckRepository checks;
    private final MemberRepository members;
    private final MealLogRepository meals;
    private final ExerciseLogRepository exercises;
    private final BodyCompositionRepository bodies;

    public DailyService(DailyCheckRepository checks, MemberRepository members, MealLogRepository meals,
                        ExerciseLogRepository exercises, BodyCompositionRepository bodies) {
        this.checks = checks;
        this.members = members;
        this.meals = meals;
        this.exercises = exercises;
        this.bodies = bodies;
    }

    /** 목록 카드 · 상세 화면 값 */
    @Transactional(readOnly = true)
    public DailyDto view(String memberId) {
        LocalDate today = LocalDate.now();
        DailyDto d = new DailyDto();
        d.today = today;

        // 오늘 기록
        List<String> types = meals.findMealTypes(memberId, today).stream()
            .map(t -> MEAL_NAMES.getOrDefault(t, t)).distinct()
            .sorted(Comparator.comparingInt(t -> MEAL_ORDER.indexOf(t) < 0 ? 99 : MEAL_ORDER.indexOf(t))).toList();
        d.todayMeals = types.size();
        d.todayMealText = String.join(" · ", types);
        d.todayExerciseCount = (int) exercises.countByMember_MemberIdAndLogDate(memberId, today);
        d.todayExerciseMin = exercises.sumMinutes(memberId, today).intValue();
        d.todayBody = bodies.findByMember_MemberIdAndInputDate(memberId, today).isPresent();

        // 인증한 날짜들
        TreeSet<LocalDate> days = new TreeSet<>();
        for (DailyCheck c : checks.findByMember_MemberIdOrderByCheckDateAsc(memberId)) days.add(c.getCheckDate());
        d.checkedToday = days.contains(today);
        d.canCheck = !d.checkedToday && hasRecord(d);
        d.total = days.size();

        // 지금 연속: 오늘 인증했으면 오늘부터, 아니면 어제부터 거꾸로 센다
        LocalDate x = d.checkedToday ? today : today.minusDays(1);
        while (days.contains(x)) { d.streak++; x = x.minusDays(1); }

        // 최장 연속 + 가장 최근 연속 기간 (받은 인증 카드)
        LocalDate runStart = null, prev = null;
        for (LocalDate day : days) {
            if (prev == null || !day.equals(prev.plusDays(1))) runStart = day;
            int len = (int) (day.toEpochDay() - runStart.toEpochDay()) + 1;
            d.longest = Math.max(d.longest, len);
            d.runStart = runStart;
            d.runEnd = day;
            d.runDays = len;
            prev = day;
        }
        d.runActive = d.runEnd != null && d.runEnd.isAfter(today.minusDays(2)); // 오늘 또는 어제까지 이어짐

        // 최근 7일
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            d.week.add(new Day(day, days.contains(day), i == 0, false));
        }

        // 이번 달 달력 (일요일 시작)
        LocalDate first = today.withDayOfMonth(1);
        int blanks = first.getDayOfWeek().getValue() % 7; // 일=0, 월=1 … 토=6
        for (int i = 0; i < blanks; i++) d.month.add(new Day(null, false, false, false));
        for (LocalDate day = first; day.getMonth() == today.getMonth(); day = day.plusDays(1)) {
            boolean ok = days.contains(day);
            if (ok) d.monthCount++;
            d.month.add(new Day(day, ok, day.equals(today), day.isAfter(today)));
        }

        // 배지: 최장 연속 기준으로 받음, 남은 일수는 지금 연속 기준
        for (int n : BADGES) d.badges.add(new Badge(n, d.longest >= n, Math.max(0, n - d.streak)));
        return d;
    }

    /** 오늘 인증하기. 안 되면 이유(글자), 되면 null */
    @Transactional
    public String check(String memberId) {
        LocalDate today = LocalDate.now();
        if (checks.findByMember_MemberIdAndCheckDate(memberId, today).isPresent()) return "오늘은 이미 인증했어요";
        DailyDto d = view(memberId);
        if (!hasRecord(d)) return "오늘 식단·운동·체성분 중 하나를 먼저 기록해 주세요";

        DailyCheck c = new DailyCheck();
        c.setMember(members.getReferenceById(memberId));
        c.setCheckDate(today);
        c.setMealCount(d.todayMeals);
        c.setExerciseMin(d.todayExerciseMin);
        c.setBodyMeasured(d.todayBody);
        checks.saveAndFlush(c); // 버튼을 두 번 눌러 같은 날 2줄이 되면 uk 위반 → 컨트롤러에서 잡음
        return null;
    }

    private static boolean hasRecord(DailyDto d) {
        return d.todayMeals > 0 || d.todayExerciseCount > 0 || d.todayBody;
    }
}
