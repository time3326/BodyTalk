package com.smhrd.service;

import com.smhrd.dto.StampDto;
import com.smhrd.dto.StampDto.Cell;
import com.smhrd.entity.DailyCheck;
import com.smhrd.entity.DailyRound;
import com.smhrd.entity.Member;
import com.smhrd.repository.DailyCheckRepository;
import com.smhrd.repository.DailyRoundRepository;
import com.smhrd.repository.MealLogRepository;
import com.smhrd.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 12/2 데일리 도장판 (예전 '연속 초록' 데일리를 바꿈. 칼로리 범위 계산은 DailyService.range 그대로)
 *  - 회원이 고른 시작일(오늘 이후 아무 날, 12/2 끝 제한 없앰)부터 30일이 한 판 (daily_round). 진행 중·시작 전에는 새 판을 못 만듦
 *  - 그날 식단을 1끼라도 기록하면 도장 1개. 그날이 지나서 넣은 기록(저장 시각 > 그날)은 안 셈. 끊김 없음
 *  - 도장 만두 = 그날 daily_check.avatar_no. 오늘 줄은 볼 때마다 이 판의 도장 만두로 맞춤(오늘은 바꿀 수 있음, 지난 날은 그대로)
 *    도장 만두는 daily_round.stamp_avatar (없으면 프로필 만두). 도장 만두를 바꿔도 프로필 만두(member.avatar_no)는 안 바뀜
 *  - 10·20·30번째 도장 = 스페셜 만두 (daily_round.sp10·sp20·sp30, 1~10). 한 판에 같은 만두 한 번만
 *  - 배지: 한 판에 도장 10개 → 10D, 20개 → 20D, 30개 → 30D
 */
@Service
public class StampService {

    private static final Map<String, String> MEAL_NAMES = Map.of(
        "BREAKFAST", "아침", "LUNCH", "점심", "DINNER", "저녁", "SNACK", "간식");
    private static final List<String> MEAL_ORDER = List.of("아침", "점심", "저녁", "간식");

    private final DailyRoundRepository rounds;
    private final DailyCheckRepository checks;
    private final MealLogRepository meals;
    private final MemberRepository members;

    public StampService(DailyRoundRepository rounds, DailyCheckRepository checks,
                        MealLogRepository meals, MemberRepository members) {
        this.rounds = rounds;
        this.checks = checks;
        this.meals = meals;
        this.members = members;
    }

    /** 목록 카드 · 도장판 · 내 정보 · 홈 값 */
    @Transactional
    public StampDto view(String memberId) {
        LocalDate today = LocalDate.now();
        StampDto d = new StampDto();
        d.today = today;
        d.minStart = today;
        Member m = members.findById(memberId).orElse(null);
        if (m == null) return d;
        d.avatar = avatar(m.getAvatarNo());

        List<DailyRound> list = rounds.findByMember_MemberIdOrderByStartDateAsc(memberId);
        if (list.isEmpty()) return d;
        LocalDate from = list.get(0).getStartDate();

        // 날짜별 식단 끼니 (그날 지나서 넣은 기록은 뺌)
        Map<LocalDate, Set<String>> mealDays = new HashMap<>();
        if (!from.isAfter(today)) {
            for (Object[] r : meals.findKcalRows(memberId, from, today)) {
                LocalDate day = (LocalDate) r[0];
                if (r[3] instanceof LocalDateTime t && t.toLocalDate().isAfter(day)) continue;
                mealDays.computeIfAbsent(day, k -> new HashSet<>()).add(MEAL_NAMES.getOrDefault((String) r[1], (String) r[1]));
            }
        }
        DailyRound cur = null, last = null;
        for (DailyRound r : list) {
            LocalDate s = r.getStartDate(), e = s.plusDays(StampDto.DAYS - 1);
            int n = count(mealDays, s, e.isAfter(today) ? today : e);
            if (n >= 10) d.total10++;
            if (n >= 20) d.total20++;
            if (n >= 30) d.total30++;
            // 12/3 뱃지 한 장씩: 판 시작일 ~ 10·20·30번째 도장 찍은 날
            List<LocalDate> got = new ArrayList<>();
            for (LocalDate x = s; !x.isAfter(e.isAfter(today) ? today : e); x = x.plusDays(1))
                if (mealDays.containsKey(x)) got.add(x);
            for (int k = 10; k <= 30; k += 10)
                if (got.size() >= k) d.badges.add(new StampDto.Badge(k, s, got.get(k - 1)));
            if (e.isBefore(today)) { last = r; d.lastCount = n; }
            else cur = r;
        }
        d.badges.sort(Comparator.comparing((StampDto.Badge b) -> b.to).thenComparingInt(b -> b.need).reversed());
        if (last != null) {
            d.lastStart = last.getStartDate();
            d.lastEnd = d.lastStart.plusDays(StampDto.DAYS - 1);
        }
        // 도장 만두 = 이 판에서 고른 만두 (없으면 프로필 만두)
        if (cur != null && cur.getStampAvatar() != null) d.avatar = avatar(cur.getStampAvatar());
        // 오늘 도장: 오늘 줄의 만두를 도장 만두로 맞춤
        if (mealDays.containsKey(today)) syncToday(m, today, mealDays.get(today).size(), d.avatar);
        Map<LocalDate, Integer> avatars = new HashMap<>();
        Map<LocalDate, DailyCheck> rows = new HashMap<>();
        for (DailyCheck c : checks.findByMember_MemberIdOrderByCheckDateAsc(memberId)) {
            rows.put(c.getCheckDate(), c);
            if (c.getAvatarNo() != null) avatars.put(c.getCheckDate(), c.getAvatarNo());
        }
        if (cur == null) { d.state = "DONE"; return d; }
        // 12/3 지난 도장인데 만두가 비어 있으면(그날 도장판을 안 열었음) 지금 찍을 만두로 고정 저장
        //      → 나중에 [찍을 만두 바꾸기]를 해도 지난 도장은 안 바뀜
        for (LocalDate x = cur.getStartDate(); x.isBefore(today); x = x.plusDays(1)) {
            if (!mealDays.containsKey(x) || avatars.containsKey(x)) continue;
            DailyCheck c = rows.get(x);
            if (c == null) {
                c = new DailyCheck();
                c.setMember(m);
                c.setCheckDate(x);
                c.setMealCount(mealDays.get(x).size());
            }
            c.setAvatarNo(d.avatar);
            checks.save(c);
            avatars.put(x, d.avatar);
        }
        d.sp10 = nz(cur.getSp10());
        d.sp20 = nz(cur.getSp20());
        d.sp30 = nz(cur.getSp30());

        d.start = cur.getStartDate();
        d.end = d.start.plusDays(StampDto.DAYS - 1);
        if (d.start.isAfter(today)) {
            d.state = "WAIT";
            d.waitDays = (int) ChronoUnit.DAYS.between(today, d.start);
            d.left = StampDto.DAYS;
        } else {
            d.state = "RUN";
            d.dayNo = (int) ChronoUnit.DAYS.between(d.start, today) + 1;
            d.left = StampDto.DAYS - d.dayNo;
        }
        Set<String> t = mealDays.getOrDefault(today, Set.of());
        d.todayStamp = d.isRunning() && !t.isEmpty();
        d.todayMeals = String.join(" · ", t.stream()
            .sorted(Comparator.comparingInt(x -> MEAL_ORDER.indexOf(x) < 0 ? 99 : MEAL_ORDER.indexOf(x))).toList());

        int order = 0;
        for (int i = 0; i < StampDto.DAYS; i++) {
            LocalDate x = d.start.plusDays(i);
            Cell c = new Cell(i + 1, x);
            c.today = x.equals(today);
            c.future = x.isAfter(today);
            if (!c.future && mealDays.containsKey(x)) {
                c.order = ++order;
                c.avatar = c.today ? d.avatar : avatars.getOrDefault(x, d.avatar);
                if (c.isMilestone()) { c.special = d.spOf(c.order); c.spName = StampDto.spName(c.special); }
            }
            d.cells.add(c);
        }
        d.count = order;
        if (d.isRunning())
            for (int k = 10; k <= 30; k += 10) if (d.count >= k && d.spOf(k) == 0) { d.spWait = k; break; }
        // 목록 카드: 최근 7일, 오늘이 맨 앞 (판 밖의 날은 빈 칸)
        for (int i = 0; i <= 6; i++) {
            LocalDate x = today.minusDays(i);
            Cell c = new Cell(0, x);
            c.today = i == 0;
            if (!x.isBefore(d.start) && mealDays.containsKey(x)) {
                c.avatar = c.today ? d.avatar : avatars.getOrDefault(x, d.avatar);
                for (Cell b : d.cells) if (b.date.equals(x)) { c.special = b.special; c.spName = b.spName; }
            }
            d.week.add(c);
        }
        return d;
    }

    /** 시작하기. 안 되면 이유(글자), 되면 null */
    @Transactional
    public String start(String memberId, LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date == null || date.isBefore(today))
            return "시작일은 오늘이나 그 뒤로 골라 주세요";
        for (DailyRound r : rounds.findByMember_MemberIdOrderByStartDateAsc(memberId))
            if (!r.getStartDate().plusDays(StampDto.DAYS - 1).isBefore(today))
                return "진행 중인 도장판이 있어서 시작일을 바꿀 수 없어요";
        DailyRound r = new DailyRound();
        r.setMember(members.getReferenceById(memberId));
        r.setStartDate(date);
        rounds.save(r);
        return null;
    }

    /** 지금 판(시작 전 · 진행 중). 없으면 null */
    private DailyRound current(String memberId) {
        LocalDate today = LocalDate.now();
        for (DailyRound r : rounds.findByMember_MemberIdOrderByStartDateAsc(memberId))
            if (!r.getStartDate().plusDays(StampDto.DAYS - 1).isBefore(today)) return r;
        return null;
    }

    /** 12/2 도장 만두 바꾸기 (이 판만). 프로필 만두(member.avatar_no)는 안 건드림 */
    @Transactional
    public boolean setStampAvatar(String memberId, Integer no) {
        if (memberId == null || no == null || no < 1 || no > 20) return false;
        DailyRound r = current(memberId);
        if (r == null) return false;
        r.setStampAvatar(no);
        rounds.save(r);
        return true;
    }

    /** 12/2 order(10·20·30)번째 도장에 스페셜 만두(1~10) 붙이기. 안 되면 이유(글자), 되면 null */
    @Transactional
    public String pickSpecial(String memberId, Integer order, Integer no) {
        if (order == null || (order != 10 && order != 20 && order != 30)) return "스페셜 만두는 10·20·30번째 도장에만 붙일 수 있어요";
        if (no == null || no < 1 || no > StampDto.SP_NAMES.length) return "스페셜 만두를 골라 주세요";
        StampDto d = view(memberId);
        if (!d.isRunning()) return "진행 중인 도장판이 없어요";
        if (d.count < order) return order + "번째 도장을 찍은 뒤에 고를 수 있어요";
        // 12/3 붙인 그날(오늘이 그 번째 도장인 날) 안에는 다시 고를 수 있음. 다음 날부터는 고정
        boolean todayTurn = d.todayStamp && d.count == order;
        if (d.spOf(order) > 0 && !todayTurn) return "이미 스페셜 만두를 붙였어요 · 붙인 날에만 바꿀 수 있어요";
        if (d.spOf(order) == no) return null;
        if (d.spUsed(no)) return "이번 판에 이미 붙인 만두예요";
        DailyRound r = current(memberId);
        r.setSp(order, no);
        rounds.save(r);
        return null;
    }

    private static int nz(Integer n) { return n == null ? 0 : n; }

    private static int count(Map<LocalDate, Set<String>> mealDays, LocalDate from, LocalDate to) {
        int n = 0;
        for (LocalDate x = from; !x.isAfter(to); x = x.plusDays(1)) if (mealDays.containsKey(x)) n++;
        return n;
    }

    private static int avatar(Integer no) { return no == null || no < 1 || no > 20 ? 5 : no; }

    /** 오늘 daily_check 줄: 없으면 만들고, 만두 번호를 도장 만두(av)로 */
    private void syncToday(Member m, LocalDate today, int mealCount, int av) {
        DailyCheck c = checks.findByMember_MemberIdAndCheckDate(m.getMemberId(), today).orElse(null);
        if (c == null) {
            c = new DailyCheck();
            c.setMember(m);
            c.setCheckDate(today);
            c.setMealCount(mealCount);
        } else if (Objects.equals(c.getAvatarNo(), av)) return;
        c.setAvatarNo(av);
        checks.save(c);
    }
}
