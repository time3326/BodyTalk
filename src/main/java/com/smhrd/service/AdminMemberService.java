package com.smhrd.service;

import com.smhrd.dto.AdminMemberDto.Join;
import com.smhrd.dto.AdminMemberDto.Row;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.dto.DailyDto;
import com.smhrd.entity.Member;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
