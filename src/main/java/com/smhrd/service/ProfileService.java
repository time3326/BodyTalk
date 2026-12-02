package com.smhrd.service;

import com.smhrd.entity.Member;
import com.smhrd.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 개인정보 수정 (member.nickname, member.password).
 * 화면: views/settings/profile.jsp, 컨트롤러: ProfileController
 */
@Service
public class ProfileService {

    /** 수정 결과. error가 null이면 성공, 아니면 field(어느 칸이 틀렸는지)와 화면에 보여 줄 문장 */
    public record Result(String field, String error) {
        static Result ok() { return new Result(null, null); }
        static Result fail(String field, String error) { return new Result(field, error); }
        public boolean success() { return error == null; }
    }

    private final MemberRepository members;
    /** 가입·로그인(RecordService)과 같은 BCrypt 방식 */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @PersistenceContext
    private EntityManager em;

    public ProfileService(MemberRepository members) {
        this.members = members;
    }

    /**
     * 닉네임과 비밀번호 수정.
     * - 닉네임: 30자 이하 (다른 회원과 같아도 됨, 11/10 팀 결정)
     * - 비밀번호: 세 칸 중 하나라도 적었을 때만 바꿈. 현재 비밀번호가 맞아야 하고, 새 비밀번호 두 칸이 같아야 함
     */
    @Transactional
    public Result update(String memberId, String nickname, String currentPassword,
                         String newPassword, String newPasswordCheck) {
        Member m = memberId == null ? null : members.findById(memberId).orElse(null);
        if (m == null) return Result.fail(null, "회원 정보를 찾을 수 없어요");

        String nick = trim(nickname);
        if (nick == null || nick.length() > 30) return Result.fail("nickname", "닉네임을 입력해 주세요 (30자 이하)");
        boolean nickChanged = !nick.equals(m.getNickname());

        boolean wantsPwChange = !isBlank(currentPassword) || !isBlank(newPassword) || !isBlank(newPasswordCheck);
        if (wantsPwChange) {
            if (isBlank(currentPassword) || !encoder.matches(currentPassword, m.getPassword())) {
                return Result.fail("currentPassword", "현재 비밀번호가 맞지 않아요");
            }
            if (isBlank(newPassword)) return Result.fail("newPassword", "새 비밀번호를 입력해 주세요");
            if (!newPassword.matches("[0-9]{8}"))   // 11/23 숫자 8자리만
                return Result.fail("newPassword", "새 비밀번호는 숫자 8자리로 입력해 주세요");
            if (!newPassword.equals(newPasswordCheck)) return Result.fail("newPassword", "새 비밀번호와 확인 칸이 같지 않아요");
            m.setPassword(encoder.encode(newPassword));
        }

        if (nickChanged) m.setNickname(nick);
        if (!nickChanged && !wantsPwChange) return Result.fail(null, "바뀐 내용이 없어요");
        members.save(m);
        return Result.ok();
    }

    /**
     * 11/23 회원 탈퇴: 비밀번호가 맞으면 이 회원의 모든 기록을 DB에서 지운다 (되돌릴 수 없음).
     * 자식 표부터 지우고 마지막에 member. 하나라도 실패하면 @Transactional 로 전부 되돌아간다.
     * 관리자로서 남긴 흔적(챌린지 개설자, 문의 답변자)은 지우지 않고 NULL 로 비운다.
     */
    private static final String[] MEMBER_TABLES = {
        "member_memory", "chatbot_log", "body_image", "body_composition", "meal_image", "meal_log",
        "exercise_log", "daily_check", "challenge_comment", "challenge_member", "coaching",
        "member_goal", "member_preference", "member_profile", "customer_inquiry", "consent_history"
    };

    @Transactional
    public Result withdraw(String memberId, String password) {
        Member m = memberId == null ? null : members.findById(memberId).orElse(null);
        if (m == null) return Result.fail(null, "회원 정보를 찾을 수 없어요");
        if (isBlank(password) || !encoder.matches(password, m.getPassword()))
            return Result.fail("leavePassword", "비밀번호가 맞지 않아 탈퇴하지 않았어요");
        em.createNativeQuery("UPDATE challenge SET created_by = NULL WHERE created_by = ?1").setParameter(1, memberId).executeUpdate();
        em.createNativeQuery("UPDATE customer_inquiry SET answered_by = NULL WHERE answered_by = ?1").setParameter(1, memberId).executeUpdate();
        for (String t : MEMBER_TABLES)
            em.createNativeQuery("DELETE FROM " + t + " WHERE member_id = ?1").setParameter(1, memberId).executeUpdate();
        em.createNativeQuery("DELETE FROM member WHERE member_id = ?1").setParameter(1, memberId).executeUpdate();
        em.clear();
        return Result.ok();
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
    private static String trim(String s) { return isBlank(s) ? null : s.trim(); }

    /** 12/2 내 만두 고르기 (1~20번). 성공이면 true */
    @Transactional
    public boolean setAvatar(String memberId, Integer no) {
        if (memberId == null || no == null || no < 1 || no > 20) return false;
        Member m = members.findById(memberId).orElse(null);
        if (m == null) return false;
        m.setAvatarNo(no);
        return true;
    }

    /** 12/2 아이디 찾기: 닉네임 + 생년월일이 같은 회원(관리자 제외)의 아이디를 앞 2글자만 보이게 가려서 */
    @Transactional(readOnly = true)
    public java.util.List<String> findIds(String nickname, java.time.LocalDate birthDate) {
        String nick = trim(nickname);
        if (nick == null || birthDate == null) return java.util.List.of();
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Member m : em.createQuery("select m from Member m where m.nickname = :n and m.birthDate = :b and m.role <> 'ADMIN' "
                + "order by m.joinedAt", Member.class).setParameter("n", nick).setParameter("b", birthDate).getResultList()) {
            String id = m.getMemberId();
            int show = id.length() <= 2 ? 1 : 2;
            out.add(id.substring(0, show) + "*".repeat(id.length() - show));
        }
        return out;
    }

    /** 12/2 비밀번호 찾기 1단계: 아이디와 생년월일이 맞는지 (관리자 계정은 여기서 못 바꿈) */
    @Transactional(readOnly = true)
    public boolean checkBirth(String memberId, java.time.LocalDate birthDate) {
        String id = trim(memberId);
        if (id == null || birthDate == null) return false;
        Member m = members.findById(id).orElse(null);
        return m != null && !"ADMIN".equals(m.getRole()) && birthDate.equals(m.getBirthDate());
    }

    /** 12/2 비밀번호 찾기 2단계: 새 비밀번호 저장 (개인정보 수정과 같은 규칙: 숫자 8자리, 두 칸 같아야 함). 성공이면 null */
    @Transactional
    public String resetPassword(String memberId, String newPassword, String newPasswordCheck) {
        Member m = members.findById(memberId).orElse(null);
        if (m == null) return "회원 정보를 찾을 수 없어요";
        if (newPassword == null || !newPassword.matches("[0-9]{8}")) return "새 비밀번호는 숫자 8자리로 입력해 주세요";
        if (!newPassword.equals(newPasswordCheck)) return "새 비밀번호 두 칸이 같지 않아요";
        m.setPassword(encoder.encode(newPassword));
        return null;
    }
}
