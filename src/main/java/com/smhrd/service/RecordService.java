package com.smhrd.service;

import com.smhrd.dto.MemberDto;
import com.smhrd.entity.BodyComposition;
import com.smhrd.entity.ConsentHistory;
import com.smhrd.entity.CustomerInquiry;
import com.smhrd.entity.ExerciseDb;
import com.smhrd.entity.ExerciseLog;
import com.smhrd.entity.FoodDb;
import com.smhrd.entity.Member;
import com.smhrd.entity.MemberGoal;
import com.smhrd.entity.MealLog;
import com.smhrd.entity.MemberPreference;
import com.smhrd.entity.MemberProfile;
import com.smhrd.repository.BodyCompositionRepository;
import com.smhrd.repository.CoachingRepository;
import com.smhrd.repository.ConsentHistoryRepository;
import com.smhrd.repository.CustomerInquiryRepository;
import com.smhrd.repository.ExerciseDbRepository;
import com.smhrd.repository.ExerciseLogRepository;
import com.smhrd.repository.FoodDbRepository;
import com.smhrd.repository.MealLogRepository;
import com.smhrd.repository.MemberGoalRepository;
import com.smhrd.repository.MemberPreferenceRepository;
import com.smhrd.repository.MemberProfileRepository;
import com.smhrd.repository.MemberRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 화면에서 보낸 값을 DB에 저장하는 자리. (가입·로그인·기록·문의)
 *
 * TODO(백엔드): 엔티티·리포지토리를 만든 뒤 각 메서드에 저장 코드를 넣기.
 *  - 폼 값(form)의 이름은 화면 input의 name과 같다.
 *  - String을 돌려주는 메서드: 문제가 있으면 화면에 보여 줄 문장, 성공하면 null
 *  - 괄호 안은 ERD 테이블 이름
 *
 * 가입·로그인은 DB에 연결됨(11/9). 나머지는 아직 저장하지 않고 성공한 것처럼 돌려준다. (화면 이동 확인용)
 */
@Service
public class RecordService {

    /** 약관 버전 (consent_history.terms_version). 약관 문구가 바뀌면 올린다 */
    private static final String TERMS_VERSION = "v1";

    private final MemberRepository members;
    private final ConsentHistoryRepository consents;
    private final BodyCompositionRepository bodies;
    private final MemberGoalRepository goals;
    private final CustomerInquiryRepository inquiries;
    private final MemberProfileRepository profiles;
    private final PageDataService data;
    private final MealLogRepository meals;
    private final ExerciseDbRepository exerciseDb;
    private final ExerciseLogRepository exerciseLogs;
    private final MemberPreferenceRepository prefs;
    private final FoodDbRepository foods;
    /** 11/20 AI 코치 챗봇 (FastAPI /chat). 생성자는 그대로 두려고 필드로 받음 */
    @Autowired @Lazy
    private CoachChatService coachChat;
    /** 설정이 바뀌면 오늘의 추천을 새로 만들게 하려고 */
    @Autowired
    private CoachingRepository coachings;
    /** 설정이 바뀌어 더는 쓰지 않는 추천의 coaching_type (20자 이내) */
    private static final String TYPE_OUTDATED = "OLD_RECOMMEND";
    /** 비밀번호 암호화 도구. 같은 비밀번호도 매번 다른 값으로 저장되고, matches()로만 비교할 수 있다 */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public RecordService(MemberRepository members, ConsentHistoryRepository consents,
                         BodyCompositionRepository bodies, MemberGoalRepository goals,
                         CustomerInquiryRepository inquiries, MemberProfileRepository profiles,
                         PageDataService data, MealLogRepository meals,
                         ExerciseDbRepository exerciseDb, ExerciseLogRepository exerciseLogs,
                         MemberPreferenceRepository prefs, FoodDbRepository foods) {
        this.members = members;
        this.consents = consents;
        this.bodies = bodies;
        this.goals = goals;
        this.inquiries = inquiries;
        this.profiles = profiles;
        this.data = data;
        this.meals = meals;
        this.exerciseDb = exerciseDb;
        this.exerciseLogs = exerciseLogs;
        this.prefs = prefs;
        this.foods = foods;
    }

    /**
     * 로그인 (member). 아이디·비밀번호가 맞으면 회원 정보, 아니면 null.
     * DB의 비밀번호는 BCrypt로 암호화돼 있어서 encoder.matches()로 비교한다.
     */
    public MemberDto login(String memberId, String password) {
        if (isBlank(memberId) || isBlank(password)) return null;
        Member m = members.findById(memberId.trim()).orElse(null);
        if (m == null || !encoder.matches(password, m.getPassword())) return null;
        return data.member(m.getMemberId());
    }

    /**
     * 가입 (member, consent_history). form: memberId, password, nickname, gender, birthDate, height, agreeTerms, agreeNotice
     * 문제가 있으면 화면에 보여 줄 문장, 저장에 성공하면 null.
     * @Transactional: 회원 저장과 동의 저장 중 하나라도 실패하면 둘 다 취소된다.
     */
    @Transactional
    public String signup(Map<String, String> form) {
        String id = trim(form.get("memberId"));
        String password = form.get("password");
        String nickname = trim(form.get("nickname"));
        String gender = form.get("gender");

        // 1) 입력값 확인 (화면에서도 막지만, 서버에서 한 번 더 확인)
        if (id == null || !id.matches("[A-Za-z0-9]{4,16}")) return "아이디는 영문·숫자 4~16자로 입력해 주세요";
        if (password == null || password.length() < 8) return "비밀번호는 8자 이상으로 입력해 주세요";
        if (nickname == null || nickname.length() > 30) return "닉네임을 입력해 주세요 (30자 이하)";
        if (!"F".equals(gender) && !"M".equals(gender)) return "성별을 선택해 주세요";

        LocalDate birthDate;
        try {
            birthDate = parseBirthDate(trim(form.get("birthDate")));   // 20051010 (8자리) 또는 2005-10-10
        } catch (DateTimeParseException | NullPointerException e) {
            return "생년월일을 확인해 주세요";
        }
        if (birthDate.isAfter(LocalDate.now()) || birthDate.getYear() < 1900) return "생년월일을 확인해 주세요";

        BigDecimal height;
        try {
            height = new BigDecimal(trim(form.get("height")));
        } catch (NumberFormatException | NullPointerException e) {
            return "키는 숫자로 입력해 주세요";
        }
        if (height.compareTo(new BigDecimal("100")) < 0 || height.compareTo(new BigDecimal("220")) > 0) {   // 11/24 100~220cm
            return "키는 100~220cm 사이로 입력해 주세요";
        }

        // 의료 판단 안내 확인 + [필수] 이용약관 동의, 둘 다 체크해야 가입
        if (form.get("agreeTerms") == null || form.get("agreeNotice") == null) return "필수 항목에 동의해 주세요";

        // 2) 아이디 중복 확인 (가입 화면 "중복 확인" 버튼과 같은 검사). 닉네임은 중복 허용(11/10 팀 결정)
        String dup = checkMemberId(id);
        if (dup != null) return dup;

        // 3) member 저장 (비밀번호는 암호화해서). role=USER, medication_type=NONE, joined_at은 엔티티 기본값
        Member m = new Member();
        m.setMemberId(id);
        m.setPassword(encoder.encode(password));
        m.setNickname(nickname);
        m.setGender(gender);
        m.setBirthDate(birthDate);
        m.setHeight(height);
        Member saved = members.save(m);

        // 4) 약관 동의 2건을 consent_history에 저장
        consents.save(consent(saved, "TERMS"));            // 이용약관
        consents.save(consent(saved, "SERVICE_NOTICE"));   // 의료 판단을 하지 않는다는 안내 확인
        return null;
    }

    /** 아이디를 쓸 수 있으면 null, 아니면 화면에 보여 줄 문장 */
    public String checkMemberId(String memberId) {
        String id = trim(memberId);
        if (id == null || !id.matches("[A-Za-z0-9]{4,16}")) return "아이디는 영문·숫자 4~16자로 입력해 주세요";
        if (members.existsById(id)) return "이미 쓰고 있는 아이디예요";
        return null;
    }

    private ConsentHistory consent(Member member, String type) {
        ConsentHistory c = new ConsentHistory();
        c.setMember(member);
        c.setConsentType(type);
        c.setAgreed(true);
        c.setAgreedAt(LocalDateTime.now());
        c.setTermsVersion(TERMS_VERSION);
        return c;
    }

    /** 글자를 숫자(BigDecimal)로. 비었거나 숫자가 아니면 null */
    private static BigDecimal decimal(String s) {
        s = trim(s);
        if (s == null) return null;
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 생년월일 글자 → 날짜. 20051010(8자리)와 2005-10-10 둘 다 받는다. 없는 날짜(20050231)는 예외 */
    private static LocalDate parseBirthDate(String s) {
        if (s != null && s.matches("\\d{8}")) {
            return LocalDate.parse(s, java.time.format.DateTimeFormatter.ofPattern("uuuuMMdd")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT));
        }
        return LocalDate.parse(s);
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /**
     * 목표·생활 패턴·건강 정보·코칭 제약이 바뀌면 부른다.
     * 오늘 저장된 추천을 '예전 추천'으로 표시 → 홈에 들어가면 오늘 추천이 없으므로 버튼 없이 식단·운동을 새로 만든다.
     * 여러 설정을 이어서 바꿔도 AI 호출은 홈에 들어갈 때 한 번뿐이다.
     */
    private void outdateToday(String memberId) {
        LocalDate today = LocalDate.now();
        var row = coachings.findFirstByMember_MemberIdAndCoachingTypeAndCoachingDateOrderByCoachingIdDesc(
                memberId, CoachingService.TYPE, today);
        while (row.isPresent()) {
            row.get().setCoachingType(TYPE_OUTDATED);
            coachings.saveAndFlush(row.get());
            row = coachings.findFirstByMember_MemberIdAndCoachingTypeAndCoachingDateOrderByCoachingIdDesc(
                    memberId, CoachingService.TYPE, today);
        }
    }

    /**
     * 복용 약 (member.medication_type·medication_status, consent_history SENSITIVE).
     * form: medicationType(NONE/DIET_DRUG/OTHER), medicationStatus(USING/STOPPED, 다이어트약일 때), sensitiveConsent(체크하면 값 있음)
     * 문제가 있으면 화면에 보여 줄 문장, 성공하면 null.
     * TODO(백엔드): 약 이름(medicationName)은 member에 medication_name 칸이 생기면 저장
     */
    @Transactional
    public String saveHealth(String memberId, Map<String, String> form) {
        if (memberId == null) return "로그인이 필요해요";
        String type = trim(form.get("medicationType"));
        if (!"NONE".equals(type) && !"DIET_DRUG".equals(type) && !"OTHER".equals(type)) {
            return "복용 중인 약을 골라 주세요";
        }
        String status = trim(form.get("medicationStatus"));
        if ("DIET_DRUG".equals(type) && !"USING".equals(status) && !"STOPPED".equals(status)) {
            return "지금 사용 중인지, 중단했는지 골라 주세요";
        }
        boolean agreed = form.get("sensitiveConsent") != null;   // 체크박스는 체크했을 때만 값이 온다
        if (!"NONE".equals(type) && !agreed) {
            return "약 정보를 저장하려면 민감정보 수집·이용에 동의해 주세요";
        }

        Member m = members.findById(memberId).orElse(null);
        if (m == null) return "회원 정보를 찾을 수 없어요";
        String newStatus = "DIET_DRUG".equals(type) ? status : null;
        boolean changed = !type.equals(m.getMedicationType())
                || !java.util.Objects.equals(newStatus, m.getMedicationStatus());
        m.setMedicationType(type);
        m.setMedicationStatus(newStatus);
        members.save(m);
        if (changed) outdateToday(memberId);

        // 민감정보 동의: 이미 유효한 동의가 있으면 새로 남기지 않는다
        if (agreed && !"NONE".equals(type)
                && consents.findFirstByMember_MemberIdAndConsentTypeAndWithdrawnAtIsNullOrderByAgreedAtDesc(memberId, "SENSITIVE").isEmpty()) {
            consents.save(consent(m, "SENSITIVE"));
        }
        return null;
    }

    /** 11/19 목표 종류 (goal.jsp 카드 2개). 예전 다이어트·벌크업·식단 관리는 없어짐 */
    public static final String GOAL_LOSS = "체중 감량";
    public static final String GOAL_FIRM = "탄탄한 몸";
    /** 11/19 탄탄한 몸 목표 체지방률 카드 값 (가운데 = 추천). 여성 18%·남성 10% 이하는 건강 문제로 고를 수 없음 */
    public static final double[] FAT_STEPS_F = {27, 23, 20};
    public static final double[] FAT_STEPS_M = {19, 15, 13};

    /** 11/19 "아직 모르겠어요" → 첫 체성분 후 추천 단계: 가운데(추천) 값, 이미 그보다 낮으면 한 단계 위 */
    public static BigDecimal recommendFatRate(String gender, Double currentRate) {
        double[] st = "M".equals(gender) ? FAT_STEPS_M : FAT_STEPS_F;
        double pick = (currentRate != null && currentRate <= st[1]) ? st[2] : st[1];
        return BigDecimal.valueOf(pick).setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * 목표 (member_goal). form: goalType, targetWeight, weeks / 11/19 탄탄한 몸은 targetFatRate(비면 "아직 모르겠어요")만, 목표 체중·목표일 없음
     * start_weight가 필수라 체성분 기록이 없으면 false → 컨트롤러가 세션에 보관했다가 첫 체성분 저장 때 다시 부른다.
     * 저장했거나, 입력값이 잘못돼 저장할 수 없으면 true (더 보관하지 않음).
     */
    @Transactional
    public void saveGoal(String memberId, Map<String, String> form) {
        if (memberId == null) return;
        String goalType = trim(form.get("goalType"));
        boolean firm = GOAL_FIRM.equals(goalType);
        if (!firm && !GOAL_LOSS.equals(goalType)) return;
        BigDecimal targetWeight = firm ? null : decimal(form.get("targetWeight"));
        if (!firm && targetWeight == null) return;
        BigDecimal targetFat = firm ? decimal(form.get("targetFatRate")) : null;
        if (targetFat != null) {   // 화면 카드 값만 (여성 18% 이하·남성 10% 이하 막기)
            Member mem = members.findById(memberId).orElse(null);
            double min = mem != null && "M".equals(mem.getGender()) ? 10 : 18;
            if (targetFat.doubleValue() <= min || targetFat.doubleValue() > 40) targetFat = null;
        }
        int weeks;
        try {
            weeks = Integer.parseInt(trim(form.get("weeks")));
            weeks = Math.max(1, Math.min(20, weeks));   // 화면 스테퍼 범위 1~20주
        } catch (NumberFormatException | NullPointerException e) {
            weeks = 8;
        }

        BodyComposition last = bodies.findFirstByMember_MemberIdOrderByInputDateDesc(memberId).orElse(null);

        // 운동 목표 종류가 같으면 진행 중인 목표를 고치고(시작일·시작값 유지), 바뀌었을 때만 새 목표를 만든다
        LocalDate today = LocalDate.now();
        MemberGoal g = null;
        for (MemberGoal old : goals.findByMember_MemberIdAndGoalStatus(memberId, "IN_PROGRESS")) {
            if (g == null && goalType.equals(old.getGoalType())) {
                g = old;
            } else {
                old.setGoalStatus("ENDED");
                old.setEndedAt(today);
            }
        }
        boolean isNew = g == null;
        if (isNew) {
            g = new MemberGoal();
            g.setMember(members.getReferenceById(memberId));
            g.setGoalType(goalType);
            g.setStartDate(today);
        }

        g.setTargetWeight(targetWeight);
        g.setTargetDate(firm ? null : g.getStartDate().plusWeeks(weeks));   // 시작일 기준. 탄탄한 몸은 기간 없음
        g.setTargetBodyFatRate(targetFat);
        if (last != null) {   // 체성분이 없으면 시작값은 비워 둠
            if (isNew) {      // 시작값은 새 목표일 때만 넣음
                g.setStartWeight(last.getWeight());
                g.setStartMuscleMass(last.getSkeletalMuscleMass());
                g.setStartBodyFatMass(last.getBodyFatMass());
            }
            if (firm && targetFat == null) {   // 이미 체성분이 있으면 바로 추천 단계로
                Member mem = members.findById(memberId).orElse(null);
                g.setTargetBodyFatRate(recommendFatRate(mem == null ? null : mem.getGender(),
                        PageDataService.fatRate(last.getBodyFatMass(), last.getWeight())));
            }
        }
        goals.save(g);
        outdateToday(memberId);
    }

    /**
     * 생활 패턴 (member_profile). form: coachingScope, dailyMealCount, weeklyWorkout
     * 회원 1명당 1행이라 있으면 고치고, 없으면 새로 만든다.
     * 화면(온보딩 2/2)에 활동량 입력 칸이 없어서 activity_level은 건드리지 않는다.
     */
    @Transactional
    public void saveProfile(String memberId, Map<String, String> form) {
        if (memberId == null) return;

        MemberProfile p = profiles.findById(memberId).orElse(null);
        if (p == null) {
            p = new MemberProfile();
            p.setMember(members.getReferenceById(memberId));   // @MapsId라 member_id는 member에서 채워진다
        }

        String before = p.getCoachingScope() + "/" + p.getDailyMealCount() + "/" + p.getWeeklyWorkoutCount();

        // 코칭 범위: 정해진 세 값만 저장
        String scope = trim(form.get("coachingScope"));
        if ("BOTH".equals(scope) || "DIET".equals(scope) || "EXERCISE".equals(scope)) {
            p.setCoachingScope(scope);
        }

        // 하루 끼니: 1~4 (4 = 3끼+야식)
        Integer meal = intInRange(form.get("dailyMealCount"), 1, 4);
        if (meal != null) p.setDailyMealCount(meal.byteValue());

        // 주당 운동 횟수: 0~7, 0이면 운동 안 함 → null
        Integer workout = intInRange(form.get("weeklyWorkout"), 0, 7);
        if (workout != null) p.setWeeklyWorkoutCount(workout == 0 ? null : workout.byteValue());

        profiles.save(p);
        String after = p.getCoachingScope() + "/" + p.getDailyMealCount() + "/" + p.getWeeklyWorkoutCount();
        if (!before.equals(after)) outdateToday(memberId);
    }

    /** 숫자로 바꿔서 min~max 안이면 그 값, 아니면 null */
    private static Integer intInRange(String s, int min, int max) {
        try {
            int n = Integer.parseInt(trim(s));
            return n >= min && n <= max ? n : null;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    /**
     * 체성분 (body_composition). form: inputDate, weight, skeletalMuscle, bodyFatMass, bodyFatRate, bmi, bmr
     * 같은 날 기록이 이미 있으면 새로 만들지 않고 그 기록을 고친다 (회원+측정일은 하루 1건).
     * bodyFatRate(체지방률)는 테이블에 칸이 없어 저장하지 않고, 읽을 때 체지방량÷체중으로 계산한다.
     */
    @Transactional
    public String saveBody(String memberId, Map<String, String> form, String inputMethod) {
        if (memberId == null) return "로그인이 필요해요";
        LocalDate inputDate;
        try {
            String d = trim(form.get("inputDate"));
            inputDate = d == null ? LocalDate.now() : LocalDate.parse(d);
        } catch (DateTimeParseException e) {
            return "측정일을 확인해 주세요";
        }
        if (inputDate.isAfter(LocalDate.now())) return "측정일은 오늘 이후로 할 수 없어요";

        BigDecimal weight = decimal(form.get("weight"));
        BigDecimal muscle = decimal(form.get("skeletalMuscle"));
        BigDecimal fat = decimal(form.get("bodyFatMass"));
        BigDecimal bmr = decimal(form.get("bmr"));
        if (weight == null || muscle == null || fat == null) {
            return "체중, 골격근량, 체지방량을 숫자로 입력해 주세요";
        }
        Member member = members.findById(memberId).orElse(null);
        if (member == null) return "회원 정보를 찾을 수 없어요";
        // 기초대사량이 비어 있으면(결과지에 없는 기종) Mifflin 공식으로 계산
        if (bmr == null) bmr = mifflinBmr(member, weight);
        if (bmr == null) return "기초대사량을 입력해 주세요";
        if (bmr.compareTo(new BigDecimal("500")) < 0 || bmr.compareTo(new BigDecimal("4000")) > 0) {
            return "기초대사량을 확인해 주세요 (kcal)";
        }
        if (weight.compareTo(new BigDecimal("30")) < 0 || weight.compareTo(new BigDecimal("250")) > 0) {   // 11/24 30~250kg
            return "체중은 30~250kg 사이로 입력해 주세요";
        }
        if (muscle.compareTo(weight) >= 0 || fat.compareTo(weight) >= 0) return "골격근량과 체지방량은 체중보다 작아야 해요";

        // BMI: 화면 값이 없으면 체중(kg) ÷ 키(m)² 로 계산
        BigDecimal bmi = decimal(form.get("bmi"));
        if (bmi == null && member.getHeight() != null && member.getHeight().signum() > 0) {
            BigDecimal m = member.getHeight().divide(new BigDecimal("100"));
            bmi = weight.divide(m.multiply(m), 1, RoundingMode.HALF_UP);
        }

        BodyComposition b = bodies.findByMember_MemberIdAndInputDate(memberId, inputDate).orElse(new BodyComposition());
        b.setMember(member);
        b.setInputDate(inputDate);
        b.setWeight(weight.setScale(1, RoundingMode.HALF_UP));
        b.setSkeletalMuscleMass(muscle.setScale(1, RoundingMode.HALF_UP));
        b.setBodyFatMass(fat.setScale(1, RoundingMode.HALF_UP));
        b.setBasalMetabolicRate(bmr.setScale(0, RoundingMode.HALF_UP).intValue());
        b.setBmi(bmi == null ? null : bmi.setScale(1, RoundingMode.HALF_UP));
        // 같은 날 직접 측정한 기록 위에 '불러오기'로 다시 저장해도 직접 측정 표시는 그대로 둔다
        boolean keepReal = "COPY".equals(inputMethod) && b.getBodyId() != null && !"COPY".equals(b.getInputMethod());
        if (!keepReal) b.setInputMethod(inputMethod == null ? "MANUAL" : inputMethod);
        bodies.save(b);
        for (MemberGoal g : goals.findByMember_MemberIdAndGoalStatus(memberId, "IN_PROGRESS")) {
            if (g.getStartWeight() == null) {
                g.setStartWeight(b.getWeight());
                g.setStartMuscleMass(b.getSkeletalMuscleMass());
                g.setStartBodyFatMass(b.getBodyFatMass());
            }
            // 11/19 탄탄한 몸 "아직 모르겠어요" → 첫 체성분으로 추천 단계 채우기
            if (GOAL_FIRM.equals(g.getGoalType()) && g.getTargetBodyFatRate() == null) {
                g.setTargetBodyFatRate(recommendFatRate(member.getGender(), PageDataService.fatRate(b.getBodyFatMass(), b.getWeight())));
            }
        }
        return null;
    }

    /** Mifflin 공식: 10 × 체중(kg) + 6.25 × 키(cm) − 5 × 나이 + (남 5 / 여 −161). 키·생년월일·성별이 없으면 null */
    private static BigDecimal mifflinBmr(Member m, BigDecimal weight) {
        if (m.getHeight() == null || m.getBirthDate() == null || m.getGender() == null) return null;
        int age = java.time.Period.between(m.getBirthDate(), LocalDate.now()).getYears();
        double v = 10 * weight.doubleValue() + 6.25 * m.getHeight().doubleValue() - 5 * age
                + ("M".equals(m.getGender()) ? 5 : -161);
        return BigDecimal.valueOf(Math.round(v));
    }

    /** 식단 (meal_log, 음식 1개 = 1줄). form: mealType(아침·점심·저녁·간식), foodName_1, foodKcal_1, foodName_2 … 저장한 게 있으면 true */
    @Transactional
    public boolean saveMeal(String memberId, Map<String, String> form) {
        String type = switch (form.getOrDefault("mealType", "").trim()) {
            case "아침" -> "BREAKFAST";
            case "점심" -> "LUNCH";
            case "저녁" -> "DINNER";
            case "간식", "야식" -> "SNACK";
            default -> mealTypeByTime();          // 끼니를 안 골랐으면 지금 시각으로
        };
        Member m = members.getReferenceById(memberId);
        String method = "PHOTO".equals(form.get("inputMethod")) ? "PHOTO" : "SEARCH";
        int saved = 0;
        for (int i = 1; i <= 30; i++) {
            // 식단 사진 올리기 화면: foodId_{번호} + servings_{번호}(0.5/1/1.5/2인분) → food_db 값 × 인분으로 계산
            String fid = form.get("foodId_" + i);
            if (!isBlank(fid)) {
                FoodDb f;
                try {
                    f = foods.findById(Integer.valueOf(fid.trim())).orElse(null);
                } catch (NumberFormatException e) {
                    f = null;
                }
                if (f == null) continue;
                BigDecimal sv = servings(form.get("servings_" + i));
                BigDecimal r = perServing(f).multiply(sv);
                MealLog log = new MealLog();
                log.setMember(m);
                log.setFood(f);
                log.setFoodName(f.getFoodName());
                log.setMealType(type);
                log.setServings(sv);
                // 11/20 화면에서 탄단지를 직접 고쳤으면 kcal_/carb_/protein_/fat_{번호}(인분 곱한 값)를 그대로 쓴다. food_db는 안 바꿈
                log.setCalories(own(form.get("kcal_" + i), one(f.getCalories(), r)));
                log.setCarbs(own(form.get("carb_" + i), one(f.getCarbs(), r)));
                log.setProtein(own(form.get("protein_" + i), one(f.getProtein(), r)));
                log.setFat(own(form.get("fat_" + i), one(f.getFat(), r)));
                log.setLogDate(LocalDate.now());
                log.setInputMethod(method);
                meals.save(log);
                saved++;
                continue;
            }
            String name = form.get("foodName_" + i);
            if (isBlank(name)) continue;          // 화면에서 지운 음식은 번호가 비어 있을 수 있음
            MealLog log = new MealLog();
            log.setMember(m);
            log.setFoodName(name.trim().length() > 150 ? name.trim().substring(0, 150) : name.trim());
            log.setMealType(type);
            log.setCalories(decimal(form.get("foodKcal_" + i))); // 칼로리를 모르면 NULL
            // 11/25 식약처 후보에서 고른 음식(food_db에 없음): 화면에서 먹은 g만큼 계산한 탄단지. 없으면 NULL
            log.setCarbs(own(form.get("foodCarb_" + i), null));
            log.setProtein(own(form.get("foodProtein_" + i), null));
            log.setFat(own(form.get("foodFat_" + i), null));
            log.setLogDate(LocalDate.now());
            log.setInputMethod("PHOTO");
            meals.save(log);
            saved++;
        }
        return saved > 0;
    }

    /** 인분: 0.5 / 1 / 1.5 / 2만 받고, 그 밖의 값은 1인분 */
    private static BigDecimal servings(String s) {
        BigDecimal v = decimal(s);
        if (v == null) return BigDecimal.ONE;
        for (String ok : new String[] {"0.5", "1", "1.5", "2"})
            if (v.compareTo(new BigDecimal(ok)) == 0) return new BigDecimal(ok);
        return BigDecimal.ONE;
    }

    /** 값 × 배수, 소수 첫째 자리 (meal_log 칸이 scale 1) */
    private static BigDecimal one(BigDecimal v, BigDecimal r) {
        return v == null ? null : v.multiply(r).setScale(1, RoundingMode.HALF_UP);
    }

    /** 직접 고친 값(0~9999, 소수 1자리). 없거나 이상하면 계산값 */
    private static BigDecimal own(String s, BigDecimal def) {
        BigDecimal v = decimal(s);
        if (v == null || v.signum() < 0 || v.compareTo(new BigDecimal("9999")) > 0) return def;
        return v.setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * 1인분 배수. food_db 영양값은 기준량(serving_size_g, 보통 100g) 기준이라
     * 1인분 용량(portion_size)이 있으면 1인분 용량 ÷ 기준량, 없으면 기준량을 1인분으로 본다.
     */
    public static BigDecimal perServing(FoodDb f) {
        BigDecimal base = f.getServingSizeG(), portion = f.getPortionSize();
        if (base == null || base.signum() <= 0 || portion == null || portion.signum() <= 0) return BigDecimal.ONE;
        return portion.divide(base, 6, RoundingMode.HALF_UP);
    }

    /**
     * 음식 이름 검색 (food_db). 이름이 검색어로 시작하는 음식 먼저, 그다음 짧은 이름 순으로 최대 8개.
     * 값은 1인분 기준: id, name, portion(예: 150g), kcal, carb, protein, fat, avoid(다이어트약 복용 시 피할 음식)
     */
    public List<Map<String, Object>> searchFoods(String q) {
        String k = trim(q);
        if (k == null) return List.of();
        return foods.findTop30ByFoodNameContaining(k).stream()
            .sorted(Comparator.comparing((FoodDb f) -> !f.getFoodName().startsWith(k))
                .thenComparingInt(f -> f.getFoodName().length()))
            .limit(8)
            .map(f -> {
                BigDecimal r = perServing(f);
                BigDecimal g = f.getPortionSize() != null && f.getPortionSize().signum() > 0 ? f.getPortionSize() : f.getServingSizeG();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", f.getFoodId());
                m.put("name", f.getFoodName());
                m.put("portion", g == null ? "" : g.stripTrailingZeros().toPlainString() + (f.getServingUnit() == null ? "g" : f.getServingUnit()));
                m.put("kcal", one(f.getCalories(), r));
                m.put("carb", one(f.getCarbs(), r));
                m.put("protein", one(f.getProtein(), r));
                m.put("fat", one(f.getFat(), r));
                m.put("avoid", Boolean.TRUE.equals(f.getAvoidForDietDrug()));
                return m;
            })
            .toList();
    }

    /** 끼니를 안 골랐을 때: 4~10시 아침, 10~15시 점심, 15~21시 저녁, 그 밖 간식 */
    private static String mealTypeByTime() {
        int h = LocalDateTime.now().getHour();
        return h >= 4 && h < 10 ? "BREAKFAST" : h < 15 && h >= 10 ? "LUNCH" : h < 21 && h >= 15 ? "DINNER" : "SNACK";
    }


    /** 체성분 기록이 없을 때 소모 칼로리 계산에 쓰는 체중 */
    private static final BigDecimal DEFAULT_WEIGHT = new BigDecimal("60");
    /** 기본 시간이 없는 운동(근력 세트 운동 등)의 시간 */
    private static final int DEFAULT_MINUTES = 10;

    /** 운동 기록 1건 삭제 (exercise_log). 본인 기록일 때만 지우고 true */
    @Transactional
    public boolean deleteExercise(String memberId, Long logId) {
        if (memberId == null || logId == null) return false;
        return exerciseLogs.deleteByLogIdAndMember_MemberId(logId, memberId) > 0;
    }

    /** 운동의 기본 시간(분): exercise_db.default_minutes, 없으면 10분 */
    public static int defaultMinutes(ExerciseDb e) {
        return e.getDefaultMinutes() != null && e.getDefaultMinutes() > 0 ? e.getDefaultMinutes() : DEFAULT_MINUTES;
    }

    /**
     * 운동 (exercise_log, 고른 운동 1개 = 1줄). 저장한 개수를 돌려준다.
     * 11/20 운동마다 입력 방식이 다르다 (exercise_db 기본값 기준):
     *  - default_sets·default_reps 둘 다 있음 → sets_{번호}(1~20) × reps_{번호}(1~500)회.
     *    걸린 시간은 기본 시간 × (세트×횟수) ÷ (기본 세트×기본 횟수)로 어림잡는다.
     *  - default_sets만 있음(플랭크) → sets_{번호} × sec_{번호}(5~600초). 시간 = 세트×초. reps는 비움.
     *  - 그 밖 → min_{번호}(1~600분). sets·reps는 비움.
     * duration_min = 위 시간(반올림, 최소 1분). 소모 칼로리 = MET × 최근 체중(kg) × 시간(시간). 체성분이 없으면 60kg.
     */
    @Transactional
    public int saveExercises(String memberId, List<Long> exerciseIds, Map<String, String> form) {
        if (exerciseIds == null || exerciseIds.isEmpty()) return 0;
        Member m = members.getReferenceById(memberId);
        BigDecimal weight = bodies.findFirstByMember_MemberIdOrderByInputDateDesc(memberId)
            .map(BodyComposition::getWeight).orElse(DEFAULT_WEIGHT);
        int saved = 0;
        for (Long id : exerciseIds.stream().distinct().toList()) {
            ExerciseDb e = exerciseDb.findById(id.intValue()).orElse(null);
            if (e == null) continue;
            Integer ds = e.getDefaultSets() == null || e.getDefaultSets() <= 0 ? null : e.getDefaultSets().intValue();
            Integer dr = e.getDefaultReps() == null || e.getDefaultReps() <= 0 ? null : e.getDefaultReps().intValue();
            ExerciseLog log = new ExerciseLog();
            double minutes;
            if (ds != null && dr != null) {                 // 세트 × 횟수
                int sets = intIn(form.get("sets_" + id), 1, 20, ds), reps = intIn(form.get("reps_" + id), 1, 500, dr);
                minutes = defaultMinutes(e) * (double) (sets * reps) / (ds * dr);
                log.setSets((byte) sets);
                log.setReps((short) reps);
            } else if (ds != null) {                        // 세트 × 초 (버티기)
                int sets = intIn(form.get("sets_" + id), 1, 20, ds), sec = intIn(form.get("sec_" + id), 5, 600, HOLD_SECONDS);
                minutes = sets * sec / 60.0;
                log.setSets((byte) sets);
            } else {                                        // 분
                minutes = intIn(form.get("min_" + id), 1, 600, defaultMinutes(e));
            }
            minutes = Math.max(1, Math.min(600, minutes));
            log.setMember(m);
            log.setExercise(e);
            log.setExerciseName(e.getExerciseName());
            log.setDurationMin((short) Math.max(1, Math.round(minutes)));
            log.setCaloriesBurned(e.getMet().multiply(weight).multiply(BigDecimal.valueOf(minutes))
                .divide(BigDecimal.valueOf(60), 1, RoundingMode.HALF_UP));
            log.setLogDate(LocalDate.now());
            log.setInputMethod("MANUAL");
            exerciseLogs.save(log);
            saved++;
        }
        return saved;
    }

    /** 플랭크처럼 버티는 운동의 1세트 기본 시간(초) */
    public static final int HOLD_SECONDS = 30;

    /** 숫자 칸 읽기: 비었거나 숫자가 아니면 기본값, 범위 밖이면 끝값 */
    private static int intIn(String s, int min, int max, int def) {
        if (isBlank(s)) return def;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(s.trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** 평소 운동 루틴 (member_preference) */
    public void saveRoutineExercises(String memberId, List<Long> exerciseIds) { }

    /**
     * AI 코치 질문 (chatbot_log). 오늘 질문 수를 다 쓰면 false.
     * FastAPI(LLM+RAG)에 질문을 보내고 답을 chatbot_log에 저장 (CoachChatService)
     */
    public boolean saveQuestion(String memberId, String message) { return coachChat.ask(memberId, message); }

    /** 11/27 topic: 홈 [식단/운동 다시 추천 받기]로 들어왔을 때 meal / ex (챗봇이 방금 물은 질문의 답으로 알아듣게) */
    public boolean saveQuestion(String memberId, String message, String topic) { return coachChat.ask(memberId, message, topic); }

    /**
     * 추천에 반영할 제약 저장 (member_preference). type: AVOID_FOOD(못 먹는 음식) / AVOID_EXERCISE(못 하는 운동)
     * 쉼표로 여러 개를 한 번에 넣을 수 있고, 이미 있는 건 건너뛴다. 문제가 있으면 화면에 보여 줄 문장, 성공하면 null.
     * AI 코치 대화에서 뽑아낸 값도 이 메서드로 저장하면 된다.
     */
    @Transactional
    public String addPreference(String memberId, String type, String item) {
        return addPreference(memberId, type, item, true);
    }

    /** refresh=false: 챗봇처럼 부른 쪽이 직접 추천을 바꾸는 경우 (오늘 추천을 남겨 둬야 그 부분만 바꿀 수 있음) */
    @Transactional
    public String addPreference(String memberId, String type, String item, boolean refresh) {
        if (memberId == null) return "로그인이 필요해요";
        if (!"AVOID_FOOD".equals(type) && !"AVOID_EXERCISE".equals(type)) return "구분을 확인해 주세요";
        if (isBlank(item)) return "내용을 입력해 주세요";
        boolean added = false;
        for (String raw : item.split("[,，]")) {
            String name = trim(raw);
            if (name == null) continue;
            if (name.length() > 100) return "항목은 100자 이하로 입력해 주세요";
            if (prefs.existsByMember_MemberIdAndPrefTypeAndItemName(memberId, type, name)) continue;
            MemberPreference pref = new MemberPreference();
            pref.setMember(members.getReferenceById(memberId));
            pref.setPrefType(type);
            pref.setItemName(name);
            prefs.save(pref);
            added = true;
        }
        if (added && refresh) outdateToday(memberId);
        return null;
    }

    /** 저장한 제약 하나 지우기 */
    @Transactional
    public void removePreference(String memberId, String type, String item) {
        removePreference(memberId, type, item, true);
    }

    /** 12/10 refresh=false: 챗봇처럼 부른 쪽이 직접 추천을 다시 만드는 경우 (오늘 추천을 남겨 둬야 그 부분만 바꿀 수 있음) */
    @Transactional
    public void removePreference(String memberId, String type, String item, boolean refresh) {
        String name = trim(item);
        if (memberId == null || name == null) return;
        boolean existed = prefs.existsByMember_MemberIdAndPrefTypeAndItemName(memberId, type, name);
        prefs.deleteByMember_MemberIdAndPrefTypeAndItemName(memberId, type, name);
        if (existed && refresh) outdateToday(memberId);
    }

    /**
     * 하루 운동 시간 저장 (member_preference, EXERCISE_MINUTES).
     * 60분은 기본값이라 행을 지우고, 120분일 때만 행을 둔다. 문제가 있으면 화면에 보여 줄 문장, 성공하면 null.
     */
    @Transactional
    public String setExerciseMinutes(String memberId, int minutes) {
        if (memberId == null) return "로그인이 필요해요";
        if (minutes != 60 && minutes != 120) return "운동 시간을 확인해 주세요";
        prefs.deleteAll(prefs.findByMember_MemberIdAndPrefTypeOrderByPrefIdAsc(memberId, "EXERCISE_MINUTES"));
        if (minutes == 120) {
            MemberPreference pref = new MemberPreference();
            pref.setMember(members.getReferenceById(memberId));
            pref.setPrefType("EXERCISE_MINUTES");
            pref.setItemName("120");
            prefs.save(pref);
        }
        return null;
    }

    /** 오늘만 제외 구분 (member_preference.pref_type, pref_date에 그 날짜). 못 먹는 음식·못 하는 운동(영구)과 따로 둔다 */
    public static final String TODAY_NO_FOOD = "TODAY_NO_FOOD";
    public static final String TODAY_NO_EXERCISE = "TODAY_NO_EXERCISE";

    /**
     * 오늘만 제외할 음식·운동 저장 (member_preference, type = TODAY_NO_FOOD / TODAY_NO_EXERCISE, 날짜 = 오늘).
     * 오늘 날짜에만 쓰이고 다음 날에는 PageDataService가 읽지 않는다. 저장할 때 지난 날짜 항목도 같이 지운다.
     * 이미 있는 건 건너뛴다. 문제가 있으면 화면에 보여 줄 문장, 성공하면 null.
     */
    @Transactional
    public String addTodayAvoid(String memberId, String type, List<String> names) {
        if (memberId == null) return "로그인이 필요해요";
        if (!TODAY_NO_FOOD.equals(type) && !TODAY_NO_EXERCISE.equals(type)) return "구분을 확인해 주세요";
        LocalDate today = LocalDate.now();
        prefs.deleteByMember_MemberIdAndPrefTypeInAndPrefDateBefore(memberId, List.of(TODAY_NO_FOOD, TODAY_NO_EXERCISE), today);
        if (names == null) return null;
        for (String raw : names) {
            String name = trim(raw);
            if (name == null) continue;
            if (name.length() > 100) name = name.substring(0, 100);
            if (prefs.existsByMember_MemberIdAndPrefTypeAndItemNameAndPrefDate(memberId, type, name, today)) continue;
            MemberPreference pref = new MemberPreference();
            pref.setMember(members.getReferenceById(memberId));
            pref.setPrefType(type);
            pref.setItemName(name);
            pref.setPrefDate(today);
            prefs.save(pref);
        }
        return null;
    }

    /** 운동 장소로 고를 수 있는 값 (화면 칩과 같은 글자). "모두"는 장소 상관없이 추천 */
    public static final List<String> PLACES = List.of("집", "야외", "헬스장");

    /**
     * 운동 장소 저장 (member_preference, EXERCISE_PLACE).
     * "모두"(기본)는 행을 지우고, 집/야외/헬스장일 때만 행을 하나 둔다. 문제가 있으면 화면에 보여 줄 문장, 성공하면 null.
     */
    @Transactional
    public String setExercisePlace(String memberId, String place) {
        return setExercisePlace(memberId, place, true);
    }

    /** refresh=false: 챗봇처럼 부른 쪽이 직접 추천을 바꾸는 경우 */
    @Transactional
    public String setExercisePlace(String memberId, String place, boolean refresh) {
        if (memberId == null) return "로그인이 필요해요";
        String p = trim(place);
        boolean all = RecommendService.PLACE_ALL.equals(p);
        if (!all && (p == null || !PLACES.contains(p))) return "운동 장소를 확인해 주세요";
        boolean changed = !p.equals(data.exercisePlace(memberId));
        prefs.deleteAll(prefs.findByMember_MemberIdAndPrefTypeOrderByPrefIdAsc(memberId, "EXERCISE_PLACE"));
        if (!all) {
            MemberPreference pref = new MemberPreference();
            pref.setMember(members.getReferenceById(memberId));
            pref.setPrefType("EXERCISE_PLACE");
            pref.setItemName(p);
            prefs.save(pref);
        }
        if (changed && refresh) outdateToday(memberId);
        return null;
    }

    /** 문의 분류 (new.jsp의 분류 버튼과 같은 글자) */
    private static final List<String> INQUIRY_CATEGORIES = List.of("계정·로그인", "기록", "코칭", "운동·영상", "기타");

    /**
     * 문의 저장 (customer_inquiry). form: category, title, content
     * 상태(status)는 엔티티 기본값 WAITING, 작성일은 자동. 문제가 있으면 화면에 보여 줄 문장, 성공하면 null.
     */
    @Transactional
    public String saveInquiry(String memberId, Map<String, String> form) {
        if (memberId == null) return "로그인이 필요해요";
        String category = trim(form.get("category"));
        String title = trim(form.get("title"));
        String content = trim(form.get("content"));

        if (category == null || !INQUIRY_CATEGORIES.contains(category)) return "분류를 선택해 주세요";
        if (title == null) return "제목을 입력해 주세요";
        if (title.length() > 100) return "제목은 100자 이하로 입력해 주세요";
        if (content == null) return "내용을 입력해 주세요";
        if (content.length() > 2000) return "내용은 2,000자 이하로 입력해 주세요";

        Member member = members.findById(memberId).orElse(null);
        if (member == null) return "회원 정보를 찾을 수 없어요";

        CustomerInquiry q = new CustomerInquiry();
        q.setMember(member);
        q.setCategory(category);
        q.setTitle(title);
        q.setContent(content);
        inquiries.save(q);
        return null;
    }

    /**
     * 관리자 답변 (customer_inquiry.answer, answered_by, answered_at, status).
     * 답변은 문의마다 1건이다. 이미 답변이 있으면 새로 달지 않고 그 답변을 고친다(답변 관리자·일시도 갱신).
     */
    @Transactional
    public void answerInquiry(Long id, String answer, String adminId) {
        String text = trim(answer);
        if (id == null || text == null || adminId == null) return;
        CustomerInquiry q = inquiries.findById(id).orElse(null);
        if (q == null) return;
        q.setAnswer(text);
        q.setAnsweredBy(members.getReferenceById(adminId));
        q.setAnsweredAt(LocalDateTime.now());
        q.setStatus("ANSWERED");
        inquiries.save(q);
    }
}
