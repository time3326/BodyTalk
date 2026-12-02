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
 *
 * 기간 단계 (phase): 모집 전(BEFORE, 목록에 안 보임) → 모집중(RECRUIT, 이때만 참여 신청) → 진행중(RUNNING) → 종료(ENDED)
 *  - 모집 기간 = recruit_start_date ~ start_date 전날. recruit_start_date가 비어 있으면 시작 전까지 모집중
 * 한마디는 저장 전에 BannedWords로 금지어(욕설·연락처·링크·약 이름)를 검사해서, 걸리면 저장하지 않는다.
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
            if ("BEFORE".equals(phase(c, today))) continue; // 모집 시작 전 챌린지는 목록에 안 보임
            if (c.getHiddenAt() != null) continue;           // 12/1 관리자가 숨긴 챌린지
            ChallengeMember cm = mineById.get(c.getChallengeId());
            ChallengeDto d = toDto(c, cm, memberId, today);
            if (cm != null && JOINED.equals(cm.getStatus())) joined.add(d);
            open.add(d); // 참여 중인 것도 카드에 '참여 중'으로 같이 보여 줌 (목업과 같음)
        }
        open.sort(Comparator.comparing((ChallengeDto d) -> !d.isRecruit())); // 모집중 먼저
        mine.stream()
            .filter(cm -> ACHIEVED.equals(cm.getStatus()) || FAILED.equals(cm.getStatus()) || "CLOSED".equals(cm.getStatus()))
            .sorted(Comparator.comparing((ChallengeMember cm) -> cm.getChallenge().getEndDate()).reversed())
            .forEach(cm -> done.add(toDto(cm.getChallenge(), cm, memberId, today)));

        Map<String, List<ChallengeDto>> r = new HashMap<>();
        r.put("joined", joined);
        r.put("open", open);
        r.put("done", done);
        return r;
    }

    // ================= 관리자 (11/17) =================

    /** 11/26 관리자 회원 관리: 한 회원이 참여한 챌린지 전부 (그만둔 것 포함, 종료된 건 달성/실패로 정리) */
    @Transactional
    public List<ChallengeDto> adminJoins(String memberId) {
        LocalDate today = LocalDate.now();
        List<ChallengeDto> out = new ArrayList<>();
        for (ChallengeMember cm : joins.findByMember_MemberId(memberId)) {
            settle(cm, today);
            ChallengeDto d = toDto(cm.getChallenge(), cm, memberId, today);
            d.joinedAt = cm.getJoinedAt() == null ? null : cm.getJoinedAt().toLocalDate();
            out.add(d);
        }
        return out;
    }

    /** 관리자 챌린지 목록: 모든 챌린지, 시작일 늦은 순 (모집 전·종료 포함) */
    @Transactional(readOnly = true)
    public List<ChallengeDto> adminList() {
        LocalDate today = LocalDate.now();
        return challenges.findAll(org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "startDate")).stream()
                .map(c -> toDto(c, null, null, today)).toList();
    }

    /**
     * 관리자 챌린지 만들기 (12/1 새 방식). form: verifyType, dailyMin(하루 인증 조건), weeks(1·2·4주), startDate,
     * ruleType, requiredCount, title, description(비우면 조건 문장으로 채움).
     * 종료일 = 시작일 + 주×7 − 1, 모집 시작일 = 시작 7일 전 (이미 지났으면 바로 모집).
     * 잘못된 값이 있으면 저장하지 않고 이유 목록을 돌려준다 (빈 목록 = 저장함)
     */
    @Transactional
    public List<String> create(Map<String, String> form, String adminId) {
        List<String> err = new ArrayList<>();
        LocalDate today = LocalDate.now();
        String title = trim(form.get("title")), desc = trim(form.get("description"));
        String verify = trim(form.get("verifyType")), rule = trim(form.get("ruleType"));
        if (title == null) err.add("제목을 입력해 주세요.");
        else if (title.length() > 100) err.add("제목은 100자까지 쓸 수 있어요.");
        if (desc != null && desc.length() > 300) err.add("설명은 300자까지 쓸 수 있어요.");
        if (!List.of("DIET", "EXERCISE", "BODY").contains(verify)) err.add("무엇을 기록할지(식단·운동·체성분) 골라 주세요.");
        if (!List.of("TOTAL_DAYS", "WEEKLY").contains(rule)) err.add("달성 기준 방식을 골라 주세요.");

        // 하루 인증 조건: 식단 1~3끼, 운동 0(아무 운동)·20·30분, 체성분은 없음
        Integer dailyMin = null;
        try { dailyMin = Integer.parseInt(trim(form.get("dailyMin"))); } catch (NumberFormatException | NullPointerException e) { }
        if ("DIET".equals(verify)) { if (dailyMin == null || dailyMin < 1 || dailyMin > 3) err.add("하루 몇 끼를 기록해야 하는지 골라 주세요."); }
        else if ("EXERCISE".equals(verify)) { if (dailyMin == null || !List.of(0, 20, 30).contains(dailyMin)) err.add("하루 운동 조건을 골라 주세요."); }
        else dailyMin = null;

        Integer weeks = null;
        try { weeks = Integer.parseInt(trim(form.get("weeks"))); } catch (NumberFormatException | NullPointerException e) { }
        if (weeks == null || !List.of(1, 2, 4).contains(weeks)) err.add("기간(1주·2주·4주)을 골라 주세요.");
        LocalDate start = date(form.get("startDate"));
        if (start == null) err.add("시작일을 입력해 주세요.");
        else if (!start.isAfter(today)) err.add("시작일은 내일 이후로 정해 주세요. 시작 전날까지 모집해요.");

        Integer count = null;
        try { count = Integer.parseInt(trim(form.get("requiredCount"))); } catch (NumberFormatException | NullPointerException e) { }
        if (count == null || count < 1) err.add("달성 기준 숫자를 1 이상으로 정해 주세요.");
        else if ("WEEKLY".equals(rule) && count > 7) err.add("주당 횟수는 7회까지예요.");
        else if ("TOTAL_DAYS".equals(rule) && weeks != null && count > weeks * 7) err.add("인증 일수가 기간(" + weeks * 7 + "일)보다 많아요.");
        if (!err.isEmpty()) return err;

        LocalDate end = start.plusDays(weeks * 7L - 1);
        LocalDate recruit = start.minusDays(7);
        Challenge c = new Challenge();
        c.setTitle(title);
        c.setVerifyType(verify);
        c.setDailyMin(dailyMin);
        c.setRuleType(rule);
        c.setRequiredCount(count);
        c.setRecruitStartDate(recruit.isAfter(today) ? recruit : null);   // 지났으면 바로 모집
        c.setStartDate(start);
        c.setEndDate(end);
        if (desc == null) {                                                // 설명을 안 쓰면 회원에게 보일 문장으로
            ChallengeDto d = new ChallengeDto();
            d.verifyType = verify; d.dailyMin = dailyMin; d.ruleType = rule; d.requiredCount = count;
            d.totalDays = weeks * 7; d.totalWeeks = weeks;
            desc = "하루 " + d.getDailyText() + " 기록하면 그날 인증돼요. "
                 + (d.isWeekly() ? weeks + "주 동안 매주 " + count + "회" : weeks * 7 + "일 중 " + count + "일") + " 인증하면 달성이에요.";
        }
        c.setDescription(desc);
        c.setCreatedBy(members.getReferenceById(adminId));
        challenges.save(c);
        return err;
    }

    /**
     * 11/17 관리자 챌린지 삭제. 참여 기록(challenge_member)과 한마디(challenge_comment)도 같이 지운다.
     * 회원의 식단·운동·체성분 기록은 그대로 남는다. 없는 챌린지면 null, 지웠으면 제목
     */
    @Transactional
    public String delete(Long challengeId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null) return null;
        comments.deleteByChallenge_ChallengeId(challengeId);
        joins.deleteByChallenge_ChallengeId(challengeId);
        challenges.delete(c);
        return c.getTitle();
    }

    /**
     * 12/1 숨기기: 진행 중·종료 챌린지는 지우지 않고 숨긴다.
     * 회원 목록·상세·신청에서 빠지고, 달성 뱃지·달성 카드·참여 기록은 남는다.
     * 진행 중에 숨기면 아직 참여 중(JOINED)인 회원은 '운영 종료'(CLOSED)로 바뀌고 뱃지는 없다
     */
    /**
     * 12/1 관리자: 한 챌린지의 참여자 목록. 참여 중 먼저, 같은 상태면 참여일 순.
     * 값(Map): nickname, memberId, joinedAt, progressText, pct, todayDone, status, statusCss
     */
    @Transactional
    public List<Map<String, Object>> adminPeople(Long challengeId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        List<Map<String, Object>> out = new ArrayList<>();
        if (c == null) return out;
        LocalDate today = LocalDate.now();
        List<ChallengeMember> list = new ArrayList<>(joins.findByChallenge_ChallengeId(challengeId));
        List<String> order = List.of(JOINED, ACHIEVED, FAILED, "CLOSED", QUIT);
        list.forEach(cm -> settle(cm, today));
        list.sort(Comparator.comparing((ChallengeMember cm) -> order.indexOf(cm.getStatus()))
                .thenComparing(cm -> cm.getJoinedAt(), Comparator.nullsLast(Comparator.naturalOrder())));
        for (ChallengeMember cm : list) {
            String id = cm.getMember().getMemberId();
            ChallengeDto d = toDto(c, cm, id, today);
            int now = d.getProgressNow(), goal = d.getProgressGoal();
            Map<String, Object> r = new HashMap<>();
            r.put("nickname", cm.getMember().getNickname());
            r.put("memberId", id);
            r.put("joinedAt", cm.getJoinedAt() == null ? null : cm.getJoinedAt().toLocalDate());
            r.put("progressText", now + " / " + goal + (d.isWeekly() ? "주 채움" : "일 인증"));
            r.put("pct", goal == 0 ? 0 : Math.min(100, now * 100 / goal));
            r.put("todayDone", JOINED.equals(cm.getStatus()) && d.todayDone);
            r.put("status", switch (cm.getStatus()) {
                case "ACHIEVED" -> "달성"; case "FAILED" -> "실패"; case "QUIT" -> "그만둠"; case "CLOSED" -> "운영 종료";
                default -> "RUNNING".equals(d.phase) ? "참여 중" : "신청함";
            });
            r.put("statusCss", switch (cm.getStatus()) {
                case "ACHIEVED" -> "done"; case "JOINED" -> "RUNNING".equals(d.phase) ? "run" : "before"; default -> "";
            });
            out.add(r);
        }
        return out;
    }

    /** 12/1 삭제는 시작 전(모집 전·모집 중)만. 진행 중·종료는 null (숨기기를 써야 함) */
    @Transactional
    public String deleteBeforeStart(Long challengeId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null) return null;
        String ph = phase(c, LocalDate.now());
        if ("RUNNING".equals(ph) || "ENDED".equals(ph)) return null;
        return delete(challengeId);
    }

    @Transactional
    public String hide(Long challengeId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null) return null;
        LocalDate today = LocalDate.now();
        for (ChallengeMember cm : joins.findByChallenge_ChallengeId(challengeId)) {
            settle(cm, today);                                    // 이미 끝난 챌린지면 달성/실패 먼저 정리
            if (JOINED.equals(cm.getStatus())) { cm.setStatus("CLOSED"); cm.setEndedAt(today); }
        }
        c.setHiddenAt(LocalDateTime.now());
        return c.getTitle();
    }

    /** 12/1 되살리기: 다시 보이게. 아직 기간 안이면 운영 종료된 회원을 참여 중으로 되돌린다 (인증은 기록에서 자동 계산이라 빠진 날 없음) */
    @Transactional
    public String unhide(Long challengeId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null) return null;
        boolean open = !LocalDate.now().isAfter(c.getEndDate());
        for (ChallengeMember cm : joins.findByChallenge_ChallengeId(challengeId))
            if ("CLOSED".equals(cm.getStatus())) {
                if (open) { cm.setStatus(JOINED); cm.setEndedAt(null); }
                else { cm.setStatus(JOINED); settle(cm, LocalDate.now()); }
            }
        c.setHiddenAt(null);
        return c.getTitle();
    }

    private static String trim(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    private static LocalDate date(String s) {
        try { return s == null || s.isBlank() ? null : LocalDate.parse(s.trim()); } catch (Exception e) { return null; }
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
        if ("BEFORE".equals(phase(c, today)) && cm == null) return null; // 모집 전에는 상세도 열지 않음
        if (c.getHiddenAt() != null) return null;                       // 12/1 숨긴 챌린지 (달성 카드는 따로 열림)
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
        d.commentCount = comments.countByChallenge_ChallengeId(challengeId);
        LocalDateTime now = LocalDateTime.now();
        for (ChallengeComment cc : comments.findTop30ByChallenge_ChallengeIdOrderByCreatedAtDesc(challengeId)) {
            CommentDto x = new CommentDto();
            x.nickname = cc.getMember().getNickname();
            Integer av = cc.getMember().getAvatarNo();
            x.avatar = av == null || av < 1 || av > 20 ? 0 : av;   // 안 고른 사람은 흰 만두
            x.content = cc.getContent();
            x.mine = cc.getMember().getMemberId().equals(memberId);
            x.ago = ago(cc.getCreatedAt(), now);
            x.dayCount = all.getOrDefault(cc.getMember().getMemberId(), Set.of()).size();
            d.comments.add(x);
        }
        return d;
    }

    // ================= 참여 · 그만두기 · 한마디 =================

    /** 참여 신청 (모집중일 때만). 안 되면 이유(글자), 되면 null */
    @Transactional
    public String join(Long challengeId, String memberId) {
        Challenge c = challenges.findById(challengeId).orElse(null);
        if (c == null || c.getHiddenAt() != null) return "없는 챌린지예요";
        switch (phase(c, LocalDate.now())) {
            case "BEFORE" -> { return "아직 모집 전이에요"; }
            case "RUNNING" -> { return "모집이 끝난 챌린지예요. 이미 시작해서 지금은 참여할 수 없어요"; }
            case "ENDED" -> { return "이미 끝난 챌린지예요"; }
            default -> { }
        }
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
        cm.setStatus(JOINED);   // 신청을 취소했다가 모집 기간에 다시 신청하는 경우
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

    /**
     * 한마디 남기기 (참여한 사람만, 40자).
     * 안 되면 화면에 보여 줄 줄 목록, 되면 빈 목록.
     * 금지어에 걸리면 걸린 항목만 한 줄씩: "약 이름) 마운자로 사용 불가"
     */
    @Transactional
    public List<String> comment(Long challengeId, String memberId, String content) {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty()) return List.of("한마디를 적어 주세요");
        if (text.length() > 40) return List.of("40자 안으로 적어 주세요");
        ChallengeMember cm = joins.findByChallenge_ChallengeIdAndMember_MemberId(challengeId, memberId).orElse(null);
        if (cm == null || QUIT.equals(cm.getStatus())) return List.of("참여한 사람만 남길 수 있어요");
        List<String> banned = BannedWords.check(text);
        if (!banned.isEmpty()) return banned;
        ChallengeComment cc = new ChallengeComment();
        cc.setChallenge(cm.getChallenge());
        cc.setMember(cm.getMember());
        cc.setContent(text);
        comments.save(cc);
        return List.of();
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
        d.verifyType = c.getVerifyType();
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
        d.dailyMin = c.getDailyMin();
        d.ruleType = c.getRuleType();
        d.requiredCount = c.getRequiredCount();
        d.recruitStartDate = c.getRecruitStartDate();
        d.startDate = c.getStartDate();
        d.endDate = c.getEndDate();
        d.totalDays = totalDays(c);
        d.totalWeeks = (d.totalDays + 6) / 7;
        d.phase = phase(c, today);
        d.hidden = c.getHiddenAt() != null;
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

    /** 기간 단계: BEFORE(모집 전) / RECRUIT(모집중) / RUNNING(진행중) / ENDED(종료) */
    private static String phase(Challenge c, LocalDate today) {
        if (today.isAfter(c.getEndDate())) return "ENDED";
        if (!today.isBefore(c.getStartDate())) return "RUNNING";
        if (c.getRecruitStartDate() != null && today.isBefore(c.getRecruitStartDate())) return "BEFORE";
        return "RECRUIT";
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
        // 12/1 하루 인증 조건(daily_min): 식단은 그날 아침·점심·저녁 중 몇 끼(간식 제외), 운동은 그날 운동 분 합계
        int min = c.getDailyMin() == null ? 0 : c.getDailyMin();
        boolean dietMin = "DIET".equals(c.getVerifyType()) && min > 1;
        boolean exMin = "EXERCISE".equals(c.getVerifyType()) && min > 0;
        Map<String, Map<LocalDate, Set<String>>> meals = new HashMap<>();
        Map<String, Map<LocalDate, Integer>> mins = new HashMap<>();
        for (Object[] row : rows) {
            String id = (String) row[0];
            LocalDate day = (LocalDate) row[1];
            LocalDateTime savedAt = (LocalDateTime) row[2];
            if (savedAt != null && savedAt.toLocalDate().isAfter(day)) continue; // 지난 날짜에 넣은 기록
            if (dietMin) {
                String type = row.length > 3 ? (String) row[3] : null;
                if (type != null && !"SNACK".equals(type))
                    meals.computeIfAbsent(id, k -> new HashMap<>()).computeIfAbsent(day, k -> new HashSet<>()).add(type);
            } else if (exMin) {
                Number m = row.length > 3 ? (Number) row[3] : null;
                mins.computeIfAbsent(id, k -> new HashMap<>()).merge(day, m == null ? 0 : m.intValue(), Integer::sum);
            } else {
                r.computeIfAbsent(id, k -> new TreeSet<>()).add(day);
            }
        }
        if (dietMin) meals.forEach((id, byDay) -> byDay.forEach((day, types) -> {
            if (types.size() >= min) r.computeIfAbsent(id, k -> new TreeSet<>()).add(day); }));
        if (exMin) mins.forEach((id, byDay) -> byDay.forEach((day, total) -> {
            if (total >= min) r.computeIfAbsent(id, k -> new TreeSet<>()).add(day); }));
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
