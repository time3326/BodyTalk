package com.smhrd.service;

import com.smhrd.dto.ChallengeCardDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.dto.ChallengeDto.CommentDto;
import com.smhrd.dto.ChallengeDto.DayDto;
import com.smhrd.entity.*;
import com.smhrd.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 챌린지: 목록 · 상세 · 참여/그만두기 · 한마디 · 달성 카드
 *
 * 인증은 따로 저장하지 않는다. challenge.verify_type에 맞는 기록 테이블
 * (meal_log / exercise_log / body_composition)을 날짜로 묶어 그때그때 센다.
 *  - 그날 기록이 1건 이상이면 그날 인증
 *  - 저장 시각(created_at) 날짜가 기록 날짜보다 늦으면 '지난 날짜에 넣은 기록' → 인증 안 됨
 *  - created_at이 비어 있는 옛 기록은 인정
 * 달성 판정은 종료일 다음 날부터, 그 회원이 화면을 열 때 한다 (JOINED → ACHIEVED/FAILED).
 */
@Service
public class ChallengeService {

    private static final String JOINED = "JOINED", ACHIEVED = "ACHIEVED", FAILED = "FAILED", QUIT = "QUIT";

    private final ChallengeRepository challenges;
    private final ChallengeMemberRepository joins;
    private final ChallengeCommentRepository comments;
    private final MemberRepository members;
    private final MealLogRepository meals;
    private final ExerciseLogRepository exercises;
    private final BodyCompositionRepository bodies;

    public ChallengeService(ChallengeRepository challenges, ChallengeMemberRepository joins,
                            ChallengeCommentRepository comments, MemberRepository members,
                            MealLogRepository meals, ExerciseLogRepository exercises,
                            BodyCompositionRepository bodies) {
        this.challenges = challenges;
        this.joins = joins;
        this.comments = comments;
        this.members = members;
        this.meals = meals;
        this.exercises = exercises;
        this.bodies = bodies;
    }

    // ================= 목록 =================

    /** 목록 화면 값: joined(참여 중) · open(참여할 수 있는) · done(완료) */
    @Transactional
    public Map<String, List<ChallengeDto>> list(String memberId) {
        LocalDate today = LocalDate.now();
        List<ChallengeMember> mine = joins.findByMember_MemberId(memberId);
        Map<Long, ChallengeMember> mineById = new HashMap<>();
        for (ChallengeMember cm : mine) {
            settle(cm, today);
            mineById.put(cm.getChallenge().getChallengeId(), cm);
        }

        List<ChallengeDto> joined = new ArrayList<>(), open = new ArrayList<>(), done = new ArrayList<>();
        for (Challenge c : challenges.findByEndDateGreaterThanEqualOrderByStartDateAsc(today)) {
            ChallengeMember cm = mineById.get(c.getChallengeId());
            ChallengeDto d = toDto(c, cm, memberId, today);
            if (cm != null && JOINED.equals(cm.getStatus())) joined.add(d);
            open.add(d); // 참여 중인 것도 카드에 '참여 중'으로 같이 보여 줌 (목업과 같음)
        }
        mine.stream()
            .filter(cm -> ACHIEVED.equals(cm.getStatus()) || FAILED.equals(cm.getStatus()))
            .sorted(Comparator.comparing((ChallengeMember cm) -> cm.getChallenge().getEndDate()).reversed())
            .forEach(cm -> done.add(toDto(cm.getChallenge(), cm, memberId, today)));

        Map<String, List<ChallengeDto>> r = new HashMap<>();
        r.put("joined", joined);
        r.put("open", open);
        r.put("done", done);
        return r;
    }

    // ================= 상세 =================

    /** 상세 화면 값. 없는 챌린지면 null */
    @Transactional
    public ChallengeDto detail(Long challengeId, String memberId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null) return null;
        LocalDate today = LocalDate.now();
        ChallengeMember cm = joins.findByChallenge_ChallengeIdAndMember_MemberId(challengeId, memberId).orElse(null);
        if (cm != null) settle(cm, today);
        ChallengeDto d = toDto(c, cm, memberId, today);

        // 날짜 칸 + 최근 자동 인증
        Set<LocalDate> my = cm == null ? Set.of() : verified(c, List.of(memberId), today).getOrDefault(memberId, Set.of());
        for (LocalDate x = c.getStartDate(); !x.isAfter(c.getEndDate()); x = x.plusDays(1)) {
            d.days.add(new DayDto(x, my.contains(x), x.equals(today), x.isAfter(today)));
        }
        LocalDate last = c.getEndDate().isBefore(today) ? c.getEndDate() : today;
        for (LocalDate x = last; !x.isBefore(c.getStartDate()) && d.recent.size() < 4; x = x.minusDays(1)) {
            d.recent.add(new DayDto(x, my.contains(x), x.equals(today), false));
        }

        // 참여자 현황 (숫자만)
        List<String> ids = joins.findActiveMemberIds(challengeId);
        Map<String, Set<LocalDate>> all = verified(c, ids, today);
        d.todayVerifiedPeople = (int) all.values().stream().filter(s -> s.contains(today)).count();
        double avg = ids.isEmpty() ? 0 : all.values().stream().mapToInt(Set::size).sum() / (double) ids.size();
        d.avgVerifiedDays = String.format("%.1f", avg);

        // 한마디
        d.commentCount = comments.countByChallenge_ChallengeIdAndHiddenFalse(challengeId);
        LocalDateTime now = LocalDateTime.now();
        for (ChallengeComment cc : comments.findTop30ByChallenge_ChallengeIdOrderByCreatedAtDesc(challengeId)) {
            CommentDto x = new CommentDto();
            x.nickname = cc.getMember().getNickname();
            x.content = cc.getContent();
            x.hidden = Boolean.TRUE.equals(cc.getHidden());
            x.mine = cc.getMember().getMemberId().equals(memberId);
            x.ago = ago(cc.getCreatedAt(), now);
            x.dayCount = all.getOrDefault(cc.getMember().getMemberId(), Set.of()).size();
            d.comments.add(x);
        }
        return d;
    }

    // ================= 참여 · 그만두기 · 한마디 =================

    /** 참여하기. 안 되면 이유(글자), 되면 null */
    @Transactional
    public String join(Long challengeId, String memberId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null) return "없는 챌린지예요";
        if (c.getEndDate().isBefore(LocalDate.now())) return "이미 끝난 챌린지예요";
        ChallengeMember cm = joins.findByChallenge_ChallengeIdAndMember_MemberId(challengeId, memberId).orElse(null);
        if (cm == null) {
            cm = new ChallengeMember();
            cm.setChallenge(c);
            cm.setMember(members.getReferenceById(memberId));
        } else if (JOINED.equals(cm.getStatus())) {
            return null; // 이미 참여 중
        } else if (!QUIT.equals(cm.getStatus())) {
            return "이미 끝낸 챌린지예요";
        }
        cm.setStatus(JOINED);   // 그만뒀다가 다시 참여하면 기록은 처음부터가 아니라 기간 전체로 다시 셈
        cm.setEndedAt(null);
        joins.save(cm);
        return null;
    }

    /** 그만두기 */
    @Transactional
    public void quit(Long challengeId, String memberId) {
        joins.findByChallenge_ChallengeIdAndMember_MemberId(challengeId, memberId).ifPresent(cm -> {
            if (JOINED.equals(cm.getStatus())) {
                cm.setStatus(QUIT);
                cm.setEndedAt(LocalDate.now());
            }
        });
    }

    /** 한마디 남기기 (참여한 사람만, 40자). 안 되면 이유, 되면 null */
    @Transactional
    public String comment(Long challengeId, String memberId, String content) {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty()) return "한마디를 적어 주세요";
        if (text.length() > 40) return "40자 안으로 적어 주세요";
        ChallengeMember cm = joins.findByChallenge_ChallengeIdAndMember_MemberId(challengeId, memberId).orElse(null);
        if (cm == null || QUIT.equals(cm.getStatus())) return "참여한 사람만 남길 수 있어요";
        ChallengeComment cc = new ChallengeComment();
        cc.setChallenge(cm.getChallenge());
        cc.setMember(cm.getMember());
        cc.setContent(text);
        // TODO(AI): 저장 전 비방·광고·개인정보 검토 → 걸리면 hidden=true, hiddenReason=ABUSE/AD/PERSONAL_INFO
        cc.setHidden(false);
        comments.save(cc);
        return null;
    }

    // ================= 달성 카드 =================

    /** 달성 카드. 달성한 챌린지가 아니면 null */
    @Transactional
    public ChallengeCardDto card(Long challengeId, String memberId) {
        ChallengeMember cm = joins.findByChallenge_ChallengeIdAndMember_MemberId(challengeId, memberId).orElse(null);
        if (cm == null) return null;
        LocalDate today = LocalDate.now();
        settle(cm, today);
        if (!ACHIEVED.equals(cm.getStatus())) return null;

        Challenge c = cm.getChallenge();
        Set<LocalDate> my = verified(c, List.of(memberId), today).getOrDefault(memberId, Set.of());
        ChallengeCardDto d = new ChallengeCardDto();
        d.id = c.getChallengeId();
        d.title = c.getTitle();
        d.startDate = c.getStartDate();
        d.endDate = c.getEndDate();
        d.nickname = cm.getMember().getNickname();
        for (LocalDate x = c.getStartDate(); !x.isAfter(c.getEndDate()); x = x.plusDays(1)) d.streak.add(my.contains(x));
        d.totalDays = d.streak.size();
        d.verifiedDays = my.size();

        BodyComposition before = bodies
            .findFirstByMember_MemberIdAndInputDateLessThanEqualOrderByInputDateDesc(memberId, c.getStartDate()).orElse(null);
        BodyComposition after = bodies
            .findFirstByMember_MemberIdAndInputDateBetweenOrderByInputDateDesc(memberId, c.getStartDate().plusDays(1), c.getEndDate().plusDays(7)).orElse(null);
        if (before != null && after != null) {
            d.weightChange = after.getWeight().subtract(before.getWeight());
            d.fatChange = after.getBodyFatMass().subtract(before.getBodyFatMass());
            d.muscleChange = after.getSkeletalMuscleMass().subtract(before.getSkeletalMuscleMass());
            d.beforeDate = before.getInputDate();
            d.afterDate = after.getInputDate();
        }
        return d;
    }

    // ================= 계산 =================

    /** 엔티티 → 화면 값 (내 인증 결과 포함) */
    private ChallengeDto toDto(Challenge c, ChallengeMember cm, String memberId, LocalDate today) {
        ChallengeDto d = new ChallengeDto();
        d.id = c.getChallengeId();
        d.title = c.getTitle();
        d.description = c.getDescription();
        d.verifyType = c.getVerifyType();
        d.ruleType = c.getRuleType();
        d.requiredCount = c.getRequiredCount();
        d.startDate = c.getStartDate();
        d.endDate = c.getEndDate();
        d.totalDays = totalDays(c);
        d.totalWeeks = (d.totalDays + 6) / 7;
        d.phase = today.isBefore(c.getStartDate()) ? "READY" : today.isAfter(c.getEndDate()) ? "ENDED" : "RUNNING";
        d.participants = joins.countByChallenge_ChallengeIdAndStatusNot(c.getChallengeId(), QUIT);
        if (cm != null) {
            d.myStatus = cm.getStatus();
            Set<LocalDate> my = verified(c, List.of(memberId), today).getOrDefault(memberId, Set.of());
            d.verifiedDays = my.size();
            d.todayDone = my.contains(today);
            d.weeksMet = weeksMet(c, my);
            long week = (today.toEpochDay() - c.getStartDate().toEpochDay()) / 7;
            d.thisWeekCount = (int) my.stream().filter(x -> (x.toEpochDay() - c.getStartDate().toEpochDay()) / 7 == week).count();
        }
        return d;
    }

    /** 종료일이 지났고 아직 JOINED면 달성/실패로 정한다 */
    private void settle(ChallengeMember cm, LocalDate today) {
        Challenge c = cm.getChallenge();
        if (!JOINED.equals(cm.getStatus()) || !today.isAfter(c.getEndDate())) return;
        String id = cm.getMember().getMemberId();
        Set<LocalDate> my = verified(c, List.of(id), today).getOrDefault(id, Set.of());
        cm.setStatus(achieved(c, my) ? ACHIEVED : FAILED);
        cm.setEndedAt(c.getEndDate());
    }

    private boolean achieved(Challenge c, Set<LocalDate> days) {
        if ("WEEKLY".equals(c.getRuleType())) return weeksMet(c, days) >= (totalDays(c) + 6) / 7;
        return days.size() >= c.getRequiredCount();
    }

    /** WEEKLY: 시작일부터 7일씩 끊어서, 기준 횟수를 채운 주가 몇 개인지 */
    private int weeksMet(Challenge c, Set<LocalDate> days) {
        Map<Long, Integer> perWeek = new HashMap<>();
        for (LocalDate x : days) perWeek.merge((x.toEpochDay() - c.getStartDate().toEpochDay()) / 7, 1, Integer::sum);
        return (int) perWeek.values().stream().filter(n -> n >= c.getRequiredCount()).count();
    }

    private int totalDays(Challenge c) {
        return (int) (c.getEndDate().toEpochDay() - c.getStartDate().toEpochDay()) + 1;
    }

    /** 회원별 인증된 날짜 (기간 시작 ~ 오늘 또는 종료일) */
    private Map<String, Set<LocalDate>> verified(Challenge c, Collection<String> memberIds, LocalDate today) {
        Map<String, Set<LocalDate>> r = new HashMap<>();
        LocalDate from = c.getStartDate();
        LocalDate to = c.getEndDate().isBefore(today) ? c.getEndDate() : today;
        if (memberIds.isEmpty() || to.isBefore(from)) return r;
        List<Object[]> rows = switch (c.getVerifyType()) {
            case "DIET" -> meals.findDays(memberIds, from, to);
            case "EXERCISE" -> exercises.findDays(memberIds, from, to);
            case "BODY" -> bodies.findDays(memberIds, from, to);
            default -> List.of();
        };
        for (Object[] row : rows) {
            String id = (String) row[0];
            LocalDate day = (LocalDate) row[1];
            LocalDateTime savedAt = (LocalDateTime) row[2];
            if (savedAt != null && savedAt.toLocalDate().isAfter(day)) continue; // 지난 날짜에 넣은 기록
            r.computeIfAbsent(id, k -> new TreeSet<>()).add(day);
        }
        return r;
    }

    /** "방금" / "10분 전" / "3시간 전" / "어제" / "11/9" */
    private static String ago(LocalDateTime t, LocalDateTime now) {
        if (t == null) return "";
        long min = Duration.between(t, now).toMinutes();
        if (min < 1) return "방금";
        if (min < 60) return min + "분 전";
        if (t.toLocalDate().equals(now.toLocalDate())) return (min / 60) + "시간 전";
        if (t.toLocalDate().equals(now.toLocalDate().minusDays(1))) return "어제";
        return t.getMonthValue() + "/" + t.getDayOfMonth();
    }
}
