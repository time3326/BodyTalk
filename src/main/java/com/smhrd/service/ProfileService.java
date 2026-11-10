package com.smhrd.service;

import com.smhrd.entity.Member;
import com.smhrd.repository.MemberRepository;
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

    public ProfileService(MemberRepository members) {
        this.members = members;
    }

    /**
     * 닉네임과 비밀번호 수정.
     * - 닉네임: 30자 이하, 다른 회원이 쓰는 닉네임이면 거절 (내 지금 닉네임은 그대로 둬도 됨)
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
        if (nickChanged && members.existsByNickname(nick)) {
            return Result.fail("nickname", "이미 쓰고 있는 닉네임이에요. 다른 닉네임을 입력해 주세요.");
        }

        boolean wantsPwChange = !isBlank(currentPassword) || !isBlank(newPassword) || !isBlank(newPasswordCheck);
        if (wantsPwChange) {
            if (isBlank(currentPassword) || !encoder.matches(currentPassword, m.getPassword())) {
                return Result.fail("currentPassword", "현재 비밀번호가 맞지 않아요");
            }
            if (isBlank(newPassword)) return Result.fail("newPassword", "새 비밀번호를 입력해 주세요");
            if (!newPassword.equals(newPasswordCheck)) return Result.fail("newPassword", "새 비밀번호와 확인 칸이 같지 않아요");
            m.setPassword(encoder.encode(newPassword));
        }

        if (nickChanged) m.setNickname(nick);
        if (!nickChanged && !wantsPwChange) return Result.fail(null, "바뀐 내용이 없어요");
        members.save(m);
        return Result.ok();
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
    private static String trim(String s) { return isBlank(s) ? null : s.trim(); }
}
