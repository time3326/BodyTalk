package com.bodytalk.service;

import com.bodytalk.dto.MemberDto;
import org.springframework.stereotype.Service;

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
 * 지금은 DB가 없으므로 저장하지 않고 성공한 것처럼 돌려준다. (화면 이동 확인용)
 */
@Service
public class RecordService {

    /**
     * 로그인 (member). 아이디·비밀번호가 맞으면 회원, 아니면 null.
     * TODO(백엔드): member에서 찾아 BCrypt로 비밀번호 확인. 지금은 아무 아이디나 통과(화면 확인용)
     */
    public MemberDto login(String memberId, String password) {
        if (memberId == null || memberId.isBlank()) return null;
        MemberDto m = new MemberDto();
        m.memberId = memberId;
        m.role = "USER";
        return m;
    }

    /** 가입 (member, consent_history). form: memberId, password, nickname, gender, birthDate, height, agreeTerms, agreeNotice */
    public String signup(Map<String, String> form) { return null; }

    /** 복용 약 (member.medication_type, 약 이름, consent_history SENSITIVE). form: medicationType, medicationName, conditionName, sensitiveConsent */
    public String saveHealth(String memberId, Map<String, String> form) { return null; }

    /**
     * 목표 (member_goal). form: goalType, targetWeight, weeks
     * start_weight가 필수라 체성분 기록이 없으면 false → 컨트롤러가 첫 체성분 저장 때 다시 부른다.
     */
    public boolean saveGoal(String memberId, Map<String, String> form) { return true; }

    /** 생활 패턴 (member_profile). form: activityLevel, coachingScope, dailyMealCount, weeklyWorkout */
    public void saveProfile(String memberId, Map<String, String> form) { }

    /** 체성분 (body_composition). form: inputDate, weight, skeletalMuscle, bodyFatMass, bodyFatRate, bmi, bmr */
    public String saveBody(String memberId, Map<String, String> form, String inputMethod) { return null; }

    /** 식단 (meal_log, 음식 1개 = 1줄). form: mealType, foodName_1, foodKcal_1, foodName_2 … */
    public boolean saveMeal(String memberId, Map<String, String> form) { return true; }

    /** 운동 (exercise_log). 소모 칼로리 = MET × 체중 × 시간. 저장한 개수를 돌려준다 */
    public int saveExercises(String memberId, List<Long> exerciseIds) {
        return exerciseIds == null ? 0 : exerciseIds.size();
    }

    /** 평소 운동 루틴 (member_preference) */
    public void saveRoutineExercises(String memberId, List<Long> exerciseIds) { }

    /**
     * AI 코치 질문 (chatbot_log). 오늘 질문 수를 다 쓰면 false.
     * TODO(AI): FastAPI(LLM+RAG)에 질문을 보내고 답을 저장
     */
    public boolean saveQuestion(String memberId, String message) { return true; }

    /** 문의 (customer_inquiry). form: category, title, content */
    public String saveInquiry(String memberId, Map<String, String> form) { return null; }

    /** 관리자 답변 (customer_inquiry.answer, answered_by, answered_at, status) */
    public void answerInquiry(Long id, String answer, String adminId) { }
}
