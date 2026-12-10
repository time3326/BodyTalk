package com.smhrd.service;

import com.smhrd.dto.AiRecommendDto;
import com.smhrd.dto.MemberDto;
import com.smhrd.dto.ProfileDto;
import com.smhrd.entity.Coaching;
import com.smhrd.entity.ExerciseDb;
import com.smhrd.repository.CoachingRepository;
import com.smhrd.repository.ExerciseDbRepository;
import com.smhrd.repository.MemberRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;   // ← AiServerClient.java가 import한 ObjectMapper와 똑같이 맞추세요

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private final ExerciseDbRepository exerciseDb;   // 12/09 '하체운동 빼줘'처럼 부위로 말한 것을 운동 부위(body_part)와 맞추려고

    public CoachingService(RecommendService recommend, CoachingRepository coachings,
                           MemberRepository members, PageDataService data, ObjectMapper om,
                           ExerciseDbRepository exerciseDb) {
        this.exerciseDb = exerciseDb;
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

    /**
     * 11/27 챗봇에서 음식·운동을 빼 달라고 했을 때: 오늘 추천은 그대로 두고, 뺀 것이 들어 있던 자리만 새것으로 바꿔 저장한다.
     * (식단은 뺀 음식이 든 끼니만, 운동은 뺀 운동 하나만 바꾼다.) 빼 달라는 조건은 호출하기 전에 이미 저장돼 있어야 새 추천에서 빠진다.
     * 오늘 추천이 없으면 전체를 새로 만든다. 예외는 recommendAndSave(memberId)와 같음 (IllegalStateException, AiServerException)
     */
    public AiRecommendDto replaceAndSave(String memberId, String part, List<String> removed) {
        if (removed == null || removed.isEmpty() || (!PART_MEAL.equals(part) && !PART_EX.equals(part)))
            return recommendAndSave(memberId, part);
        AiRecommendDto prev = today(memberId);
        if (prev == null) return recommendAndSave(memberId);

        AiRecommendDto fresh = recommend.recommend(memberId);   // 제외 조건이 반영된 새 추천: 바꿀 자리를 채울 후보로만 쓴다
        boolean changed = PART_MEAL.equals(part) ? replaceMeals(prev, fresh, removed) : replaceExercises(prev, fresh, removed, bodyParts());
        if (changed) save(memberId, prev);                       // 오늘 추천에 뺀 게 없었으면 저장할 것도 없음
        return prev;
    }

    private static boolean replaceMeals(AiRecommendDto prev, AiRecommendDto fresh, List<String> removed) {
        if (prev.meals == null || fresh == null || fresh.meals == null) return false;
        boolean changed = false;
        for (int i = 0; i < prev.meals.size(); i++) {
            AiRecommendDto.Meal old = prev.meals.get(i);
            if (!hasAny(old.foodNames, removed)) continue;
            AiRecommendDto.Meal repl = null;
            for (AiRecommendDto.Meal m : fresh.meals) {
                if (old.type != null && old.type.equals(m.type) && !hasAny(m.foodNames, removed)) { repl = m; break; }
            }
            if (repl == null) continue;
            addNum(prev, "totalKcal", num(repl.kcal) - num(old.kcal));   // 하루 합계를 바뀐 끼니만큼 고침
            prev.meals.set(i, repl);
            changed = true;
        }
        return changed;
    }

    /** 운동 id → 부위. 조회 실패 시 빈 맵(이름 비교만 함) */
    private Map<Long, String> bodyParts() {
        Map<Long, String> m = new HashMap<>();
        try { for (ExerciseDb e : exerciseDb.findAll()) m.put(e.getExerciseId().longValue(), e.getBodyPart()); } catch (RuntimeException ignored) { }
        return m;
    }

    private static boolean replaceExercises(AiRecommendDto prev, AiRecommendDto fresh, List<String> removed, Map<Long, String> parts) {
        if (prev.exercises == null || fresh == null || fresh.exercises == null) return false;
        List<AiRecommendDto.Exercise> list = new ArrayList<>(prev.exercises);
        Set<Long> used = exerciseIds(prev);
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            AiRecommendDto.Exercise old = list.get(i);
            if (old.stretch) continue;                            // 11/28 스트레칭은 빼 달라고 해도 항상 맨 위에 둔다
            if (!matches(old.exerciseName, removed) && !RecommendService.avoidsBodyPart(parts.get(old.exerciseId), removed)) continue;
            boolean stretch = Boolean.TRUE.equals(old.stretch);
            AiRecommendDto.Exercise best = null;
            for (AiRecommendDto.Exercise e : fresh.exercises) {   // 같은 종류(스트레칭/운동)이고 시간이 가장 비슷한 새 운동
                if (e.exerciseId == null || used.contains(e.exerciseId) || matches(e.exerciseName, removed)
                        || RecommendService.avoidsBodyPart(parts.get(e.exerciseId), removed)) continue;
                if (Boolean.TRUE.equals(e.stretch) != stretch) continue;
                if (best == null || Math.abs(num(e.minutes) - num(old.minutes)) < Math.abs(num(best.minutes) - num(old.minutes))) best = e;
            }
            String field = stretch ? "stretchMinutes" : "exerciseMinutes";
            if (best == null) {                                   // 바꿀 후보가 없으면 그 운동만 뺀다
                addNum(prev, field, -num(old.minutes));
                list.remove(i--);
            } else {
                addNum(prev, field, num(best.minutes) - num(old.minutes));
                used.add(best.exerciseId);
                list.set(i, best);
            }
            changed = true;
        }
        prev.exercises = list;
        return changed;
    }

    /** 이름 목록 중 하나라도 removed 와 (포함 관계로) 겹치는지 */
    private static boolean hasAny(List<String> names, List<String> removed) {
        if (names == null) return false;
        for (String n : names) if (matches(n, removed)) return true;
        return false;
    }

    private static boolean matches(String name, List<String> removed) {
        if (name == null || name.isBlank()) return false;
        for (String r : removed) {
            if (r == null || r.isBlank()) continue;
            if (name.contains(r) || r.contains(name)) return true;
        }
        return false;
    }

    private static double num(Object o) { return o instanceof Number n ? n.doubleValue() : 0; }

    /** DTO의 숫자 필드(int/long/double 어느 것이든)에 값을 더한다. 필드가 없거나 못 쓰면 건너뜀 */
    private static void addNum(Object target, String field, double delta) {
        if (delta == 0) return;
        try {
            java.lang.reflect.Field f = target.getClass().getField(field);
            double v = num(f.get(target)) + delta;
            Class<?> t = f.getType();
            if (t == int.class || t == Integer.class) f.set(target, (int) Math.round(v));
            else if (t == long.class || t == Long.class) f.set(target, Math.round(v));
            else if (t == double.class || t == Double.class) f.set(target, v);
        } catch (ReflectiveOperationException | RuntimeException ignored) { }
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
                .map(c -> withStretch(parse(c), memberId))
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
        if (c == null) return null;
        String memberId = null;
        try { memberId = c.getMember().getMemberId(); } catch (RuntimeException ignored) { }   // 회원 번호는 프록시에서도 읽힘. 못 읽으면 스트레칭 보정만 건너뜀
        return withStretch(parse(c), memberId);
    }

    /** 오늘 저장된 가장 최근 추천. 없거나 읽을 수 없으면 null */
    public AiRecommendDto today(String memberId) {
        return coachings
                .findFirstByMember_MemberIdAndCoachingTypeAndCoachingDateOrderByCoachingIdDesc(
                        memberId, TYPE, LocalDate.now())
                .map(c -> withStretch(parse(c), memberId))
                .filter(r -> fitsScope(r, memberId))   // 코칭 범위를 바꿨는데 오늘 추천이 옛 범위로 만든 것이면 없는 것으로 → 홈이 새로 만든다
                .orElse(null);
    }

    /** 저장된 추천이 지금 코칭 범위(식단만 / 운동만 / 둘 다)에 필요한 것을 갖고 있는지 */
    private boolean fitsScope(AiRecommendDto r, String memberId) {
        if (r == null) return false;
        ProfileDto p = data.profile(memberId);
        String scope = p == null ? null : p.coachingScope;
        boolean hasMeals = r.meals != null && !r.meals.isEmpty();
        boolean hasEx = r.exercises != null && !r.exercises.isEmpty();
        if ("DIET".equals(scope)) return hasMeals;
        if ("EXERCISE".equals(scope)) return hasEx;
        return hasMeals && hasEx;   // 둘 다(기본)
    }

    /**
     * 11/28 저장된 추천에 스트레칭이 없으면(옛 추천, 챗봇에서 빼 달라고 한 경우 등) exercise_db에서 가져와 맨 위에 넣는다.
     * 저장된 추천을 꺼내는 모든 길(today·latest·read)이 여기를 지나므로 홈 카드에서 스트레칭이 빠지지 않는다.
     * 스트레칭을 못 넣어도 추천은 그대로 보여 준다.
     */
    private AiRecommendDto withStretch(AiRecommendDto r, String memberId) {
        if (r == null || memberId == null) return r;
        try {
            recommend.ensureStretching(r, memberId);
        } catch (RuntimeException ignored) { }
        return r;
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
