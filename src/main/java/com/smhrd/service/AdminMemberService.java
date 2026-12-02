package com.smhrd.service;

import com.smhrd.dto.AdminMemberDto.Join;
import com.smhrd.dto.AdminMemberDto.Row;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.dto.DailyDto;
import com.smhrd.entity.BodyComposition;
import com.smhrd.entity.ChallengeMember;
import com.smhrd.entity.CustomerInquiry;
import com.smhrd.entity.Member;
import com.smhrd.entity.MemberGoal;
import com.smhrd.entity.MemberPreference;
import com.smhrd.entity.MemberProfile;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 11/26 관리자 회원 관리 (멘토 피드백 A안: 관리자 전용 화면, DB 변경 없음).
 * 목록: member(관리자 빼고) + 진행 중 목표 + 가장 최근 기록 날짜 + 참여 챌린지 수
 * 펼치기: 그 회원의 챌린지 참여(challenge_member) + 데일리 기록(daily_check) 진행 상황. 읽기만 한다
 */
@Service
public class AdminMemberService {

    private final EntityManager em;
    private final ChallengeService challenge;

    public AdminMemberService(EntityManager em, ChallengeService challenge) {
        this.em = em;
        this.challenge = challenge;
    }

    /** 회원 목록 (가입 최근 순, 관리자 계정 제외) */
    @Transactional(readOnly = true)
    public List<Row> rows() {
        List<Member> members = em.createQuery(
                "select m from Member m where m.role <> 'ADMIN' order by m.joinedAt desc", Member.class).getResultList();

        Map<String, String> goals = new HashMap<>();
        for (Object[] r : em.createQuery("select g.member.memberId, g.goalType from MemberGoal g "
                + "where g.goalStatus = 'IN_PROGRESS' order by g.goalId asc", Object[].class).getResultList())
            goals.put((String) r[0], (String) r[1]);   // 진행 중이 여러 개면 가장 최근 것(goal_id 큰 것)이 남음

        Map<String, LocalDate> last = new HashMap<>();
        for (String q : List.of("select x.member.memberId, max(x.logDate) from MealLog x group by x.member.memberId",
                                "select x.member.memberId, max(x.logDate) from ExerciseLog x group by x.member.memberId",
                                "select x.member.memberId, max(x.inputDate) from BodyComposition x group by x.member.memberId"))
            for (Object[] r : em.createQuery(q, Object[].class).getResultList())
                if (r[1] != null) last.merge((String) r[0], (LocalDate) r[1], (a, b) -> a.isAfter(b) ? a : b);

        Map<String, Integer> joins = new HashMap<>();
        for (Object[] r : em.createQuery("select cm.member.memberId, count(cm) from ChallengeMember cm "
                + "group by cm.member.memberId", Object[].class).getResultList())
            joins.put((String) r[0], ((Number) r[1]).intValue());
        Set<String> daily = new HashSet<>(em.createQuery(
                "select distinct d.member.memberId from DailyCheck d", String.class).getResultList());

        List<Row> out = new ArrayList<>();
        for (Member m : members) {
            Row r = new Row();
            r.memberId = m.getMemberId();
            r.nickname = m.getNickname();
            r.joinedAt = m.getJoinedAt() == null ? null : m.getJoinedAt().toLocalDate();
            r.goalType = goals.get(m.getMemberId());
            r.lastRecord = last.get(m.getMemberId());
            r.challengeCount = joins.getOrDefault(m.getMemberId(), 0) + (daily.contains(m.getMemberId()) ? 1 : 0);
            out.add(r);
        }
        return out;
    }

    /** 펼친 회원의 참여 챌린지 (참여일 최근 순). 데일리 기록을 시작했으면 맨 위에 한 줄 */
    @Transactional
    public List<Join> joins(String memberId) {
        List<Join> out = new ArrayList<>();
        for (ChallengeDto d : challenge.adminJoins(memberId)) {
            Join j = new Join();
            j.title = d.title;
            j.kind = d.getVerifyLabel();
            j.kindCss = d.verifyType == null ? "" : d.verifyType.toLowerCase();
            j.start = d.startDate;
            j.end = d.endDate;
            j.joinedAt = d.joinedAt;
            int now = d.getProgressNow(), goal = d.getProgressGoal();
            j.progressText = now + " / " + goal + (d.isWeekly() ? "주 채움" : "일 인증");
            j.pct = goal == 0 ? 0 : Math.min(100, now * 100 / goal);
            j.status = switch (d.myStatus == null ? "" : d.myStatus) {
                case "ACHIEVED" -> "달성";
                case "FAILED" -> "실패";
                case "QUIT" -> "그만둠";
                case "CLOSED" -> "운영 종료";
                default -> "RECRUIT".equals(d.phase) || "BEFORE".equals(d.phase) ? "시작 전" : "진행 중";
            };
            out.add(j);
        }
        out.sort(Comparator.comparing((Join j) -> j.joinedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        // 데일리 기록: 첫 인증일부터 30일씩 한 판. 관리자 화면은 daily_check만 읽는다 (자동 인증을 만들지 않음)
        List<LocalDate> days = em.createQuery("select d.checkDate from DailyCheck d where d.member.memberId = :id "
                + "order by d.checkDate asc", LocalDate.class).setParameter("id", memberId).getResultList();
        if (!days.isEmpty()) {
            LocalDate today = LocalDate.now(), first = days.get(0);
            long idx = Math.max(0, ChronoUnit.DAYS.between(first, today)) / DailyDto.ROUND_DAYS;
            LocalDate rs = first.plusDays(idx * DailyDto.ROUND_DAYS), re = rs.plusDays(DailyDto.ROUND_DAYS - 1);
            int dayNo = (int) ChronoUnit.DAYS.between(rs, today) + 1;
            Join j = new Join();
            j.title = "데일리 기록 챌린지";
            j.kind = "데일리";
            j.kindCss = "daily";
            j.start = rs;
            j.end = re;
            j.periodNote = "(" + (idx + 1) + "번째 판)";
            j.joinedAt = first;
            // 데일리는 날마다 기록으로 다시 판정해서(초록·주황) daily_check 줄 수 = 인증 일수가 아님 → 이번 판 며칠째만 보여 줌
            j.progressText = dayNo + "일째 / " + DailyDto.ROUND_DAYS + "일";
            j.pct = Math.min(100, dayNo * 100 / DailyDto.ROUND_DAYS);
            j.status = "진행 중";
            out.add(0, j);
        }
        return out;
    }

    /**
     * 12/1 멘토 피드백 1번: 회원 상세(히스토리). 관리자 회원 목록에서 아이디를 누르면 열린다. 읽기만 한다.
     * 다이어트약 말고 다른 복용 약(민감정보 동의 항목)과 비밀번호는 넣지 않는다.
     * 화면 값은 Map으로 넘긴다 (JSP EL이 키로 읽음). 없는 회원·관리자 계정이면 null
     */
    @Transactional
    public Map<String, Object> detail(String memberId) {
        Member m = memberId == null ? null : em.find(Member.class, memberId);
        if (m == null || "ADMIN".equals(m.getRole())) return null;
        LocalDate today = LocalDate.now();
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("memberId", m.getMemberId());
        d.put("nickname", m.getNickname());
        LocalDate joined = m.getJoinedAt() == null ? null : m.getJoinedAt().toLocalDate();
        d.put("joinedAt", joined);
        d.put("joinDays", joined == null ? null : ChronoUnit.DAYS.between(joined, today) + 1);

        // 기본 정보
        d.put("gender", "M".equals(m.getGender()) ? "남" : "F".equals(m.getGender()) ? "여" : "-");
        d.put("age", m.getBirthDate() == null ? null : java.time.Period.between(m.getBirthDate(), today).getYears());
        d.put("height", m.getHeight());
        d.put("dietDrug", !"DIET_DRUG".equals(m.getMedicationType()) ? "아니요"
                : "STOPPED".equals(m.getMedicationStatus()) ? "먹다가 끊음" : "복용 중");
        MemberProfile pf = em.find(MemberProfile.class, memberId);
        List<String> life = new ArrayList<>();
        if (pf != null) {
            String scope = pf.getCoachingScope();
            if (scope != null) life.add("DIET".equals(scope) ? "식단만" : "EXERCISE".equals(scope) ? "운동만" : "식단+운동");
            if (pf.getWeeklyWorkoutCount() != null) life.add("주 " + pf.getWeeklyWorkoutCount() + "회 운동");
            if (pf.getDailyMealCount() != null) life.add("하루 " + pf.getDailyMealCount() + "끼");
            d.put("activity", pf.getActivityLevel());
        }
        d.put("life", life.isEmpty() ? "-" : String.join(" · ", life));
        List<String> avoidFood = new ArrayList<>(), avoidEx = new ArrayList<>();
        for (MemberPreference p : em.createQuery("select p from MemberPreference p where p.member.memberId = :id order by p.prefId",
                MemberPreference.class).setParameter("id", memberId).getResultList())
            ("AVOID_EXERCISE".equals(p.getPrefType()) ? avoidEx : avoidFood).add(p.getItemName());
        d.put("avoidFood", avoidFood);
        d.put("avoidEx", avoidEx);

        // 히스토리 (날짜순, 아래에서 정렬). kind: goal/ch/qa, css: g(초록)/a(주황)/b(파랑)/""(회색)
        List<Map<String, Object>> hist = new ArrayList<>();
        if (joined != null) hist.add(ev(joined, "goal", "g", "가입", "", ""));

        // 목표 기록 (최근 순)
        List<Map<String, Object>> goals = new ArrayList<>();
        MemberGoal cur = null;
        for (MemberGoal g : em.createQuery("select g from MemberGoal g where g.member.memberId = :id order by g.goalId desc",
                MemberGoal.class).setParameter("id", memberId).getResultList()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("type", g.getGoalType());
            r.put("start", g.getStartDate());
            r.put("end", g.getEndedAt() != null ? g.getEndedAt() : g.getTargetDate());
            String target = g.getTargetWeight() != null ? g.getTargetWeight().stripTrailingZeros().toPlainString() + "kg"
                    : g.getTargetBodyFatRate() != null ? "체지방률 " + g.getTargetBodyFatRate().stripTrailingZeros().toPlainString() + "%" : "-";
            r.put("range", (g.getStartWeight() == null ? "" : g.getStartWeight().stripTrailingZeros().toPlainString() + "kg → ") + target);
            String st = g.getGoalStatus();
            r.put("status", "IN_PROGRESS".equals(st) ? "진행 중" : "COMPLETED".equals(st) ? "완료" : "바꿈");
            r.put("statusCss", "IN_PROGRESS".equals(st) ? "g" : "COMPLETED".equals(st) ? "solid" : "");
            goals.add(r);
            if (cur == null && "IN_PROGRESS".equals(st)) cur = g;
            if (g.getStartDate() != null) hist.add(ev(g.getStartDate(), "goal", "g", "목표 ", g.getGoalType() + " " + target, " 시작"));
            if ("COMPLETED".equals(st) && g.getEndedAt() != null) hist.add(ev(g.getEndedAt(), "goal", "g", "목표 ", g.getGoalType(), " 완료"));
        }
        d.put("goals", goals);
        d.put("goalType", cur == null ? null : cur.getGoalType());

        // 체성분 (최근 3번은 표, 전부 히스토리)
        List<BodyComposition> bodies = em.createQuery("select b from BodyComposition b where b.member.memberId = :id "
                + "order by b.inputDate desc, b.bodyId desc", BodyComposition.class).setParameter("id", memberId).getResultList();
        d.put("bodies", bodies.subList(0, Math.min(3, bodies.size())));
        for (BodyComposition b : bodies)
            if (b.getInputDate() != null && b.getWeight() != null)
                hist.add(ev(b.getInputDate(), "goal", "", "체성분 측정 ", b.getWeight().stripTrailingZeros().toPlainString() + "kg", ""));

        // 목표 진행 % (체중 감량: 시작 체중 → 목표 체중 중 지금 어디쯤인지)
        Integer pct = null;
        String pctText = cur == null ? "진행 중인 목표가 없어요" : cur.getGoalType();
        BigDecimal nowW = bodies.isEmpty() ? null : bodies.get(0).getWeight();
        if (cur != null && cur.getStartWeight() != null && cur.getTargetWeight() != null && nowW != null) {
            double total = cur.getStartWeight().doubleValue() - cur.getTargetWeight().doubleValue();
            if (total != 0) pct = (int) Math.max(0, Math.min(100, Math.round((cur.getStartWeight().doubleValue() - nowW.doubleValue()) * 100 / total)));
            pctText = cur.getStartWeight().stripTrailingZeros().toPlainString() + " → " + nowW.stripTrailingZeros().toPlainString()
                    + "kg (목표 " + cur.getTargetWeight().stripTrailingZeros().toPlainString() + ")";
        }
        d.put("goalPct", pct);
        d.put("goalPctText", pctText);

        // 최근 30일 기록 (식단·운동·체성분 점)
        LocalDate from = today.minusDays(29);
        Set<LocalDate> meal = new HashSet<>(em.createQuery("select distinct x.logDate from MealLog x where x.member.memberId = :id "
                + "and x.logDate between :f and :t", LocalDate.class).setParameter("id", memberId).setParameter("f", from).setParameter("t", today).getResultList());
        Set<LocalDate> ex = new HashSet<>(em.createQuery("select distinct x.logDate from ExerciseLog x where x.member.memberId = :id "
                + "and x.logDate between :f and :t", LocalDate.class).setParameter("id", memberId).setParameter("f", from).setParameter("t", today).getResultList());
        Set<LocalDate> body = new HashSet<>();
        for (BodyComposition b : bodies) if (b.getInputDate() != null && !b.getInputDate().isBefore(from) && !b.getInputDate().isAfter(today)) body.add(b.getInputDate());
        List<Map<String, Object>> days = new ArrayList<>();
        int any = 0;
        for (LocalDate x = from; !x.isAfter(today); x = x.plusDays(1)) {
            Map<String, Object> c = new HashMap<>();
            c.put("date", x);
            c.put("m", meal.contains(x));
            c.put("e", ex.contains(x));
            c.put("b", body.contains(x));
            c.put("today", x.equals(today));
            if (meal.contains(x) || ex.contains(x) || body.contains(x)) any++;
            days.add(c);
        }
        d.put("days", days);
        d.put("from", from);
        d.put("recordDays", any);
        d.put("mealDays", meal.size());
        d.put("exDays", ex.size());
        d.put("bodyDays", body.size());

        // 챌린지 (회원 목록에서 펼쳐 보던 표를 그대로 씀)
        List<Join> joins = joins(memberId);
        d.put("joins", joins);
        int achieved = 0, running = 0, failed = 0;
        for (Join j : joins) {
            if ("달성".equals(j.status)) achieved++;
            else if ("진행 중".equals(j.status) || "시작 전".equals(j.status)) running++;
            else if ("실패".equals(j.status)) failed++;
            if (j.joinedAt != null) hist.add(ev(j.joinedAt, "ch", "b", "챌린지 ", j.title, "데일리".equals(j.kind) ? " 시작" : " 참여"));
        }
        for (ChallengeMember cm : em.createQuery("select cm from ChallengeMember cm join fetch cm.challenge where cm.member.memberId = :id "
                + "and cm.endedAt is not null", ChallengeMember.class).setParameter("id", memberId).getResultList()) {
            String s = cm.getStatus();
            if ("ACHIEVED".equals(s)) hist.add(ev(cm.getEndedAt(), "ch", "g", "챌린지 ", cm.getChallenge().getTitle(), " 달성 · 뱃지 받음"));
            else if ("FAILED".equals(s)) hist.add(ev(cm.getEndedAt(), "ch", "", "챌린지 ", cm.getChallenge().getTitle(), " 실패"));
            else if ("QUIT".equals(s)) hist.add(ev(cm.getEndedAt(), "ch", "", "챌린지 ", cm.getChallenge().getTitle(), " 그만둠"));
            else if ("CLOSED".equals(s)) hist.add(ev(cm.getEndedAt(), "ch", "", "챌린지 ", cm.getChallenge().getTitle(), " 운영 종료"));
        }
        d.put("chAchieved", achieved);
        d.put("chRunning", running);
        d.put("chFailed", failed);

        // 문의 (최근 순)
        List<CustomerInquiry> qs = em.createQuery("select q from CustomerInquiry q where q.member.memberId = :id order by q.createdAt desc",
                CustomerInquiry.class).setParameter("id", memberId).getResultList();
        int waiting = 0;
        for (CustomerInquiry q : qs) {
            if (!"ANSWERED".equals(q.getStatus())) waiting++;
            if (q.getCreatedAt() != null) hist.add(ev(q.getCreatedAt().toLocalDate(), "qa", "WAITING".equals(q.getStatus()) ? "a" : "", "문의 ", q.getTitle(), " 남김"));
            if (q.getAnsweredAt() != null) hist.add(ev(q.getAnsweredAt().toLocalDate(), "qa", "", "문의 ", q.getTitle(), " 답변 완료"));
        }
        d.put("inquiries", qs);
        d.put("waiting", waiting);

        hist.sort(Comparator.comparing((Map<String, Object> e) -> (LocalDate) e.get("date")).reversed());
        d.put("history", hist);
        return d;
    }

    private static Map<String, Object> ev(LocalDate date, String kind, String css, String pre, String bold, String post) {
        Map<String, Object> e = new HashMap<>();
        e.put("date", date);
        e.put("kind", kind);
        e.put("css", css);
        e.put("pre", pre);
        e.put("bold", bold);
        e.put("post", post);
        return e;
    }
}
