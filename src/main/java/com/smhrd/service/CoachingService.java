package com.smhrd.service;

import com.smhrd.dto.AiRecommendDto;
import com.smhrd.dto.MemberDto;
import com.smhrd.entity.Coaching;
import com.smhrd.repository.CoachingRepository;
import com.smhrd.repository.MemberRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;   // ← AiServerClient.java가 import한 ObjectMapper와 똑같이 맞추세요

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** AI 추천을 받아 coaching 테이블에 저장하고, 저장된 추천을 다시 꺼내는 서비스 */
@Service
public class CoachingService {

    public static final String TYPE = "DAILY_RECOMMEND";   // coaching_type (20자 이내)
    public static final String PART_MEAL = "meal";          // 11/27 식단만 다시 추천
    public static final String PART_EX = "ex";              // 11/27 운동만 다시 추천

    private final RecommendService recommend;
    private final CoachingRepository coachings;
    private final MemberRepository members;
    private final PageDataService data;
    private final ObjectMapper om;

    public CoachingService(RecommendService recommend, CoachingRepository coachings,
                           MemberRepository members, PageDataService data, ObjectMapper om) {
        this.recommend = recommend;
        this.coachings = coachings;
        this.members = members;
        this.data = data;
        this.om = om;
    }

    /** 추천 받기 + 저장. 예외는 RecommendService와 같음 (IllegalStateException, AiServerException) */
    public AiRecommendDto recommendAndSave(String memberId) {
        AiRecommendDto res = recommend.recommend(memberId);   // 오래 걸리는 AI 호출은 트랜잭션 밖에서
        save(memberId, res);
        return res;
    }

    /**
     * 11/27 식단 또는 운동 한쪽만 다시 추천 (part = "meal" / "ex", 그 밖의 값은 전체).
     * 오늘 추천이 이미 있으면 그 추천을 바탕으로 한쪽만 새것으로 바꿔 저장한다 (다른 쪽은 그대로).
     * 새 추천이 직전과 같은 조합이면 한 번만 다시 만든다. 오늘 추천이 없으면 전체를 새로 만든다.
     * 예외는 recommendAndSave(memberId)와 같음 (IllegalStateException, AiServerException)
     */
    public AiRecommendDto recommendAndSave(String memberId, String part) {
        if (!PART_MEAL.equals(part) && !PART_EX.equals(part)) return recommendAndSave(memberId);
        AiRecommendDto prev = today(memberId);
        if (prev == null) return recommendAndSave(memberId);

        AiRecommendDto res = recommend.recommend(memberId);
        if (samePart(prev, res, part)) res = recommend.recommend(memberId);   // 직전과 같으면 한 번만 다시

        if (PART_MEAL.equals(part)) {
            res.exercises = prev.exercises;          // 운동은 그대로, 식단만 새것
        } else {
            res.meals = prev.meals;                  // 식단은 그대로, 운동만 새것
            res.totalKcal = prev.totalKcal;
            res.summary = prev.summary;
        }
        save(memberId, res);
        return res;
    }

    private static boolean samePart(AiRecommendDto a, AiRecommendDto b, String part) {
        return PART_EX.equals(part) ? exerciseIds(a).equals(exerciseIds(b)) : foodIds(a).equals(foodIds(b));
    }

    private static Set<Long> foodIds(AiRecommendDto r) {
        Set<Long> s = new HashSet<>();
        if (r != null && r.meals != null) for (AiRecommendDto.Meal m : r.meals) if (m.foodIds != null) s.addAll(m.foodIds);
        return s;
    }

    private static Set<Long> exerciseIds(AiRecommendDto r) {
        Set<Long> s = new HashSet<>();
        if (r != null && r.exercises != null) for (AiRecommendDto.Exercise e : r.exercises) if (e.exerciseId != null) s.add(e.exerciseId);
        return s;
    }

    /** 추천 결과를 coaching 테이블에 한 줄로 저장 */
    private void save(String memberId, AiRecommendDto res) {
        Coaching c = new Coaching();
        c.setMember(members.getReferenceById(memberId));
        c.setCoachingType(TYPE);
        c.setCoachingDate(LocalDate.now());
        try {
            c.setRecommendation(om.writeValueAsString(res));   // 추천 결과 전체를 JSON 문자열로
        } catch (Exception e) {
            throw new IllegalStateException("추천 결과를 저장하지 못했어요");
        }
        c.setReason(res.summary);
        c.setDrugNotice(drugNotice(data.member(memberId)));
        coachings.save(c);
    }

    /** 가장 최근에 저장된 추천 (홈 화면용: 체성분을 입력할 때 만든 추천). 없거나 읽을 수 없으면 null */
    public AiRecommendDto latest(String memberId) {
        return coachings
                .findFirstByMember_MemberIdAndCoachingTypeOrderByCoachingIdDesc(memberId, TYPE)
                .map(this::parse)
                .orElse(null);
    }

    /** 11/19 홈 카드: 가장 최근에 저장된 추천 줄 (날짜를 같이 보여 주려고 Coaching 그대로). 없으면 null */
    public Coaching latestRow(String memberId) {
        return coachings
                .findFirstByMember_MemberIdAndCoachingTypeOrderByCoachingIdDesc(memberId, TYPE)
                .orElse(null);
    }

    /** 저장된 추천 줄 → 추천 내용. 읽을 수 없으면 null */
    public AiRecommendDto read(Coaching c) {
        return c == null ? null : parse(c);
    }

    /** 오늘 저장된 가장 최근 추천. 없거나 읽을 수 없으면 null */
    public AiRecommendDto today(String memberId) {
        return coachings
                .findFirstByMember_MemberIdAndCoachingTypeAndCoachingDateOrderByCoachingIdDesc(
                        memberId, TYPE, LocalDate.now())
                .map(this::parse)
                .orElse(null);
    }

    private AiRecommendDto parse(Coaching c) {
        try {
            return om.readValue(c.getRecommendation(), AiRecommendDto.class);
        } catch (Exception e) {
            return null;
        }
    }

    /** RecommendService.avoidDietDrugFoods와 같은 기준으로 약 복용 안내 문구 만들기 */
    private static String drugNotice(MemberDto m) {
        if (m == null) return null;
        boolean dietDrug = "DIET_DRUG".equals(m.medicationType) || "OBESITY".equals(m.medicationType);
        return dietDrug && "USING".equals(m.medicationStatus)
                ? "다이어트약 복용 중이라 피해야 할 음식을 제외하고 추천했어요" : null;
    }
}
