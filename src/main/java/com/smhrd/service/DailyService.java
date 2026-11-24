package com.smhrd.service;

import com.smhrd.dto.DailyDto;
import com.smhrd.dto.DailyDto.Cell;
import com.smhrd.dto.DailyDto.Day;
import com.smhrd.entity.DailyCheck;
import com.smhrd.entity.MemberGoal;
import com.smhrd.entity.MemberProfile;
import com.smhrd.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 데일리 기록 챌린지 (11/13 새 규칙). 운영자가 열지 않는 상시 챌린지, 참여하기 없이 모든 회원에게 보인다.
 *
 * 하루 판정 (그날 식단·운동·체성분 기록으로 계산. 그날 지나서 넣은 기록은 안 셈)
 *  - 초록: 식단 1끼 이상 + 칼로리가 내 범위 안 (코칭 범위 '운동만'이면 식단 1끼 + 운동 1건, 칼로리 안 봄)
 *  - 주황: 기록은 있지만 범위 초과 · 목표의 70% 미만 · 식단 없음
 *  - 하양: 기록이 하나도 없음
 *  오늘은 '오늘 먹은 건 다 기록했어요' 버튼을 누르면 판정, 지난 날은 버튼을 안 눌렀어도 기록으로 판정한다.
 *
 * 30일 한 판: 처음 버튼을 누른 날(daily_check 첫 줄)부터 30일씩.
 * 연속 구간: 하양이면 끊김. 주황은 끊지 않고 일수에도 안 더함. 한 구간에 주황 3번째가 오면 끊김. 판이 바뀌어도 끊김.
 * 배지: 구간이 끝날 때(또는 지금 구간) 14일마다 14일 배지 1개 + 남은 날이 7일 이상이면 7일 배지 1개.
 *       한 판 30일이 모두 초록이면 스페셜 만두 1개.
 */
@Service
public class DailyService {

    private static final Map<String, String> MEAL_NAMES = Map.of(
        "BREAKFAST", "아침", "LUNCH", "점심", "DINNER", "저녁", "SNACK", "간식");
    private static final List<String> MEAL_ORDER = List.of("아침", "점심", "저녁", "간식");

    /** 체중 감량: 일주일에 몸무게의 2%를 빼는 속도. 체중 1kg ≈ 7,700kcal */
    private static final double LOSS_RATE_PER_WEEK = 0.02;
    private static final double KCAL_PER_KG = 7700;

    private final DailyCheckRepository checks;
    private final MemberRepository members;
    private final MealLogRepository meals;
    private final ExerciseLogRepository exercises;
    private final BodyCompositionRepository bodies;
    private final MemberProfileRepository profiles;
    private final MemberGoalRepository goals;

    public DailyService(DailyCheckRepository checks, MemberRepository members, MealLogRepository meals,
                        ExerciseLogRepository exercises, BodyCompositionRepository bodies,
                        MemberProfileRepository profiles, MemberGoalRepository goals) {
        this.checks = checks;
        this.members = members;
        this.meals = meals;
        this.exercises = exercises;
        this.bodies = bodies;
        this.profiles = profiles;
        this.goals = goals;
    }

    /** 하루 기록 모음 */
    private static class DayRec {
        Set<String> mealTypes = new HashSet<>();
        double kcal;
        int exercise;
        boolean body;
        boolean any() { return !mealTypes.isEmpty() || exercise > 0 || body; }
    }

    /** 목록 카드 · 상세 화면 값 */
    @Transactional
    public DailyDto view(String memberId) {
        LocalDate today = LocalDate.now();
        DailyDto d = new DailyDto();
        d.today = today;

        // 11/18 자동 인증: 오늘 식단·운동·체성분 기록이 1건이라도 있으면 버튼 없이 오늘 칸을 판정한다.
        // daily_check(오늘 줄)를 자동으로 만들거나 끼니 수·운동 분을 최신 값으로 고친다. 판정 자체는 기록으로 매번 다시 계산
        autoCheck(memberId, today);

        // 내 칼로리 범위 · 코칭 범위 · 끼니 수
        MemberProfile p = profiles.findById(memberId).orElse(null);
        d.exerciseOnly = p != null && "EXERCISE".equals(p.getCoachingScope());
        d.mealPlan = p != null && p.getDailyMealCount() != null ? p.getDailyMealCount() : 0;
        setRange(d, memberId, p);

        // 첫 인증일 = 첫 판 시작일
        List<DailyCheck> list = checks.findByMember_MemberIdOrderByCheckDateAsc(memberId);
        d.checkedToday = list.stream().anyMatch(c -> c.getCheckDate().equals(today));
        LocalDate first = list.isEmpty() ? null : list.get(0).getCheckDate();
        d.started = first != null;

        // 기록 모으기 (첫 판 시작일 또는 7일 전부터 오늘까지)
        LocalDate from = first == null || first.isAfter(today.minusDays(6)) ? today.minusDays(6) : first;
        Map<LocalDate, DayRec> recs = load(memberId, from, today);

        // 오늘
        DayRec t = recs.getOrDefault(today, new DayRec());
        List<String> types = t.mealTypes.stream().map(x -> MEAL_NAMES.getOrDefault(x, x)).distinct()
            .sorted(Comparator.comparingInt(x -> MEAL_ORDER.indexOf(x) < 0 ? 99 : MEAL_ORDER.indexOf(x))).toList();
        d.todayMeals = types.size();
        d.todayMealText = String.join(" · ", types);
        d.todayKcal = (int) Math.round(t.kcal);
        d.todayExerciseCount = (int) exercises.countByMember_MemberIdAndLogDate(memberId, today);
        d.todayExerciseMin = exercises.sumMinutes(memberId, today).intValue();
        d.todayBody = t.body;
        d.todayReason = judge(t, d);
        d.todayTone = tone(d.todayReason);
        d.canCheck = !d.checkedToday && t.any();

        // 하루씩 판정 (오늘은 버튼을 눌렀을 때만)
        Map<LocalDate, String> tones = new HashMap<>();
        for (LocalDate x = from; !x.isAfter(today); x = x.plusDays(1)) {
            if (x.equals(today) && !d.checkedToday) continue;
            tones.put(x, tone(judge(recs.getOrDefault(x, new DayRec()), d)));
        }

        if (first != null) walkRounds(d, first, today, tones);
        else {
            // 아직 시작 전: 오늘부터 30일 미리보기
            d.roundStart = today;
            d.roundEnd = today.plusDays(DailyDto.ROUND_DAYS - 1);
            d.roundNo = 1;
            d.roundDay = 1;
            d.specialPossible = true;
            for (int i = 0; i < DailyDto.ROUND_DAYS; i++)
                d.cells.add(new Cell(i + 1, today.plusDays(i), i == 0 ? "now" : "f", false));
        }

        // 목록 카드: 최근 7일 (판 시작 전 날은 빈 동그라미)
        for (int i = 6; i >= 0; i--) {
            LocalDate x = today.minusDays(i);
            String tn = first == null || x.isBefore(first) ? "" : tones.getOrDefault(x, "");
            d.week.add(new Day(x, tn, i == 0));
        }
        return d;
    }

    /** 첫 판부터 오늘까지 걸으며 판·연속 구간·배지를 센다 */
    private void walkRounds(DailyDto d, LocalDate first, LocalDate today, Map<LocalDate, String> tones) {
        long idx = ChronoUnit.DAYS.between(first, today) / DailyDto.ROUND_DAYS;
        d.roundNo = (int) idx + 1;
        d.roundStart = first.plusDays(idx * DailyDto.ROUND_DAYS);
        d.roundEnd = d.roundStart.plusDays(DailyDto.ROUND_DAYS - 1);
        d.roundDay = (int) ChronoUnit.DAYS.between(d.roundStart, today) + 1;

        int run = 0, runOrange = 0, roundGreen = 0;
        LocalDate runStart = null;
        Set<LocalDate> brokeAt = new HashSet<>();
        for (LocalDate x = first; !x.isAfter(today); x = x.plusDays(1)) {
            // 새 판 시작: 지난 구간 마감
            if (x.equals(first) || ChronoUnit.DAYS.between(first, x) % DailyDto.ROUND_DAYS == 0) {
                if (!x.equals(first)) {
                    addBadges(d, run);
                    if (roundGreen == DailyDto.ROUND_DAYS) markSpecial(d, x.minusDays(1));
                }
                run = 0; runOrange = 0; runStart = null; roundGreen = 0;
                d.roundBadge7 = 0; d.roundBadge14 = 0; d.roundSpecial = 0;   // 11/24 새 판: 데일리 '내 배지'는 다시 0부터
            }
            String tn = tones.get(x);
            if (tn == null) continue;              // 오늘 아직 안 누름
            if ("g".equals(tn)) {
                if (runStart == null) runStart = x;
                run++;
                roundGreen++;
                if (run == 7 || run == 14 || run == 30) d.cardsGot.add(0, new DailyDto.CardGot(run, runStart, x)); // 11/23 카드 모음집
            } else if ("o".equals(tn)) {
                runOrange++;
                if (runOrange > DailyDto.ORANGE_LIMIT) {   // 3번째 주황 → 끊김
                    addBadges(d, run);
                    brokeAt.add(x);
                    run = 0; runOrange = 0; runStart = null;
                } else if (runStart == null) runStart = x;
            } else {                                // 하양 → 끊김
                addBadges(d, run);
                run = 0; runOrange = 0; runStart = null;
            }
        }
        addBadges(d, run);                          // 지금 구간도 받은 만큼 셈
        if (roundGreen == DailyDto.ROUND_DAYS) markSpecial(d, d.roundEnd);

        d.streak = run;
        d.runOrange = runOrange;
        d.runStart = runStart;

        // 이번 판 30칸
        for (int i = 0; i < DailyDto.ROUND_DAYS; i++) {
            LocalDate x = d.roundStart.plusDays(i);
            String css;
            if (x.isAfter(today)) css = "f";
            else if (x.equals(today) && !d.checkedToday) css = "now";
            else {
                css = tones.getOrDefault(x, "w");
                if ("g".equals(css)) d.green++;
                else if ("o".equals(css)) d.orange++;
                else d.white++;
                if (x.equals(today)) css += " now";
            }
            d.cells.add(new Cell(i + 1, x, css, brokeAt.contains(x)));
        }
        d.specialPossible = d.orange == 0 && d.white == 0;
    }

    /** 한 판 30일 모두 초록 → 스페셜 만두 +1, 축하 띠용으로 그 판 기간을 기억 (마지막 것이 남음) */
    private static void markSpecial(DailyDto d, LocalDate roundEnd) {
        d.special++;
        d.roundSpecial++;
        d.specialEnd = roundEnd;
        d.specialStart = roundEnd.minusDays(DailyDto.ROUND_DAYS - 1);
    }

    /** 한 구간의 초록 일수로 배지: 14일마다 14일 배지, 남은 7일 이상이면 7일 배지 */
    private static void addBadges(DailyDto d, int run) {
        d.badge14 += run / 14;
        d.roundBadge14 += run / 14;
        if (run % 14 >= 7) { d.badge7++; d.roundBadge7++; }
    }

    /** 판정 이유 → 칸 색 */
    private static String tone(String reason) {
        return switch (reason) {
            case "OK", "NO_RANGE" -> "g";
            case "NONE" -> "w";
            default -> "o";
        };
    }

    /** 하루 판정 이유 */
    private static String judge(DayRec r, DailyDto d) {
        if (!r.any()) return "NONE";
        if (d.exerciseOnly) return !r.mealTypes.isEmpty() && r.exercise > 0 ? "OK" : "NO_EXERCISE";
        if (r.mealTypes.isEmpty()) return "NO_MEAL";
        if (d.kcalTarget == null) return "NO_RANGE";
        if (r.kcal > d.kcalHigh) return "OVER";
        if (r.kcal < d.kcalLow) return "LOW";
        return "OK";
    }

    /** 11/18 식단 화면 '오늘 영양'의 목표 칼로리: 데일리와 같은 계산 (체성분이 없으면 kcalTarget = null) */
    @Transactional(readOnly = true)
    public DailyDto range(String memberId) {
        DailyDto d = new DailyDto();
        MemberProfile p = profiles.findById(memberId).orElse(null);
        d.exerciseOnly = p != null && "EXERCISE".equals(p.getCoachingScope());
        setRange(d, memberId, p);
        return d;
    }

    /**
     * 내 칼로리 범위. 목표 칼로리 = 최근 기초대사량 × 활동 계수(주 운동 횟수)
     *  - 체중 감량: 주 2% 감량 속도 (하루 적자 = 체중 × 0.02 × 7700 ÷ 7 = 체중 × 22kcal). 기초대사량 아래로는 안 내림
     *               (그래서 대부분은 목표가 기초대사량에 붙고, 실제 속도는 주 2%보다 느림). 범위: 기초대사량 ~ 목표 (목표가 기초대사량이면 +10%까지)
     *  - 탄탄한 몸 (11/19): -200 (근육은 지키며 체지방만 천천히, 기초대사량 아래로는 안 내림), 범위 70% ~ 110%
     *  - 그 밖(목표 없음): 그대로, 범위 70% ~ 110%
     * 체성분이 없으면 범위 없음 → 칼로리는 안 보고 식단 1끼면 초록
     */
    private void setRange(DailyDto d, String memberId, MemberProfile p) {
        var body = bodies.findFirstByMember_MemberIdOrderByInputDateDesc(memberId).orElse(null);
        Integer bmr = body == null ? null : body.getBasalMetabolicRate();
        if (bmr == null || bmr <= 0) return;
        int w = p != null && p.getWeeklyWorkoutCount() != null ? p.getWeeklyWorkoutCount() : 0;
        double factor = w >= 5 ? 1.725 : w >= 3 ? 1.55 : w >= 1 ? 1.375 : 1.2;
        double tdee = bmr * factor;
        String goal = goals.findByMember_MemberIdAndGoalStatus(memberId, "IN_PROGRESS").stream()
            .map(MemberGoal::getGoalType).findFirst().orElse("");
        double target, high;
        if (goal.equals("체중 감량")) {
            // 주 2% 감량: 체중 70kg이면 하루 약 1,540kcal 적자. 기초대사량 아래로는 안 내림
            double deficit = body.getWeight() != null
                ? body.getWeight().doubleValue() * LOSS_RATE_PER_WEEK * KCAL_PER_KG / 7
                : 500;   // 체중을 모르면 예전 값
            target = Math.max(bmr, tdee - deficit);
            high = 1.0;
        }
        else if (goal.equals("탄탄한 몸")) { target = Math.max(bmr, tdee - 200); high = 1.1; }
        else { target = tdee; high = 1.1; }
        d.kcalTarget = Math.max(bmr, round10(target));          // round10 때문에 기초대사량 밑으로 내려가지 않게
        boolean floorBmr = goal.equals("체중 감량") || goal.equals("탄탄한 몸");
        // 감량·탄탄한 몸은 기초대사량보다 적게 먹으면 '너무 적음'(주황)
        d.kcalLow = floorBmr ? Math.max(bmr, round10(target * 0.7)) : round10(target * 0.7);
        // 목표가 기초대사량에 붙으면 초록 범위가 한 점이 되므로 기초대사량의 +10%까지는 허용
        d.kcalHigh = Math.max(d.kcalTarget, round10(Math.max(target * high, bmr * 1.1)));
    }

    private static int round10(double v) { return (int) Math.round(v / 10) * 10; }

    /** 기간 안 날짜별 기록. 그날이 지나서 넣은 기록(저장 시각 > 그날)은 안 셈 */
    private Map<LocalDate, DayRec> load(String memberId, LocalDate from, LocalDate to) {
        Map<LocalDate, DayRec> m = new HashMap<>();
        for (Object[] r : meals.findKcalRows(memberId, from, to)) {
            LocalDate day = (LocalDate) r[0];
            if (late(day, r[3])) continue;
            DayRec x = m.computeIfAbsent(day, k -> new DayRec());
            x.mealTypes.add((String) r[1]);
            if (r[2] != null) x.kcal += ((BigDecimal) r[2]).doubleValue();
        }
        for (Object[] r : exercises.findDays(List.of(memberId), from, to)) {
            LocalDate day = (LocalDate) r[1];
            if (late(day, r[2])) continue;
            m.computeIfAbsent(day, k -> new DayRec()).exercise++;
        }
        for (Object[] r : bodies.findDays(List.of(memberId), from, to)) {
            LocalDate day = (LocalDate) r[1];
            if (late(day, r[2])) continue;
            m.computeIfAbsent(day, k -> new DayRec()).body = true;
        }
        return m;
    }

    private static boolean late(LocalDate day, Object createdAt) {
        return createdAt instanceof LocalDateTime t && t.toLocalDate().isAfter(day);
    }

    /** 11/18 오늘 기록이 있으면 daily_check 오늘 줄을 저장(없으면 새로, 있으면 값만 갱신) */
    private void autoCheck(String memberId, LocalDate today) {
        DayRec t = load(memberId, today, today).getOrDefault(today, new DayRec());
        if (!t.any()) return;
        DailyCheck c = checks.findByMember_MemberIdAndCheckDate(memberId, today).orElseGet(() -> {
            DailyCheck n = new DailyCheck();
            n.setMember(members.getReferenceById(memberId));
            n.setCheckDate(today);
            return n;
        });
        Set<String> types = new HashSet<>();
        for (String x : t.mealTypes) types.add(MEAL_NAMES.getOrDefault(x, x));
        c.setMealCount(types.size());
        c.setExerciseMin(exercises.sumMinutes(memberId, today).intValue());
        c.setBodyMeasured(t.body);
        checks.save(c);
    }

    /** (11/18부터 화면에서 안 씀: 자동 인증) 오늘 버튼 누르기 ('오늘 먹은 건 다 기록했어요' / '주황으로 기록 남기기'). 안 되면 이유(글자), 되면 null */
    @Transactional
    public String check(String memberId) {
        LocalDate today = LocalDate.now();
        if (checks.findByMember_MemberIdAndCheckDate(memberId, today).isPresent()) return "오늘은 이미 인증했어요";
        DailyDto d = view(memberId);
        if (!d.canCheck) return "오늘 식단·운동·체성분 중 하나를 먼저 기록해 주세요";

        DailyCheck c = new DailyCheck();
        c.setMember(members.getReferenceById(memberId));
        c.setCheckDate(today);
        c.setMealCount(d.todayMeals);
        c.setExerciseMin(d.todayExerciseMin);
        c.setBodyMeasured(d.todayBody);
        checks.saveAndFlush(c); // 버튼을 두 번 눌러 같은 날 2줄이 되면 uk 위반 → 컨트롤러에서 잡음
        return null;
    }
}
