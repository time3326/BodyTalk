package com.smhrd.controller;

import com.smhrd.service.PageDataService;
import com.smhrd.service.ProfileService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 개인정보 수정 (상단 메뉴 "개인정보 수정")
 * 화면: views/settings/profile.jsp
 */
@Controller
public class ProfileController {

    private final ProfileService profile;
    private final PageDataService data;

    public ProfileController(ProfileService profile, PageDataService data) {
        this.profile = profile;
        this.data = data;
    }

    @GetMapping("/settings/profile")
    public String profile() { return "settings/profile"; }

    @PostMapping("/settings/profile")
    public String save(@RequestParam String nickname,
                       @RequestParam(required = false) String currentPassword,
                       @RequestParam(required = false) String newPassword,
                       @RequestParam(required = false) String newPasswordCheck,
                       HttpSession session, RedirectAttributes ra) {
        ProfileService.Result r = profile.update(SessionKeys.loginId(session), nickname,
                currentPassword, newPassword, newPasswordCheck);
        if (!r.success()) {
            ra.addFlashAttribute("error", r.error());
            ra.addFlashAttribute("errorField", r.field());
            ra.addFlashAttribute("nickname", nickname);   // 고치던 닉네임을 다시 채워 줌
            return "redirect:/settings/profile";
        }
        SessionKeys.refreshMember(data, session);         // 상단 닉네임을 바로 새 값으로
        ra.addAttribute("msg", "개인정보를 저장했어요");
        return "redirect:/settings/profile";
    }

    /** 11/23 회원 탈퇴: 확인 창에서 비밀번호를 한 번 더 받고, 맞으면 DB에서 삭제 후 로그아웃 */
    /** 12/2 내 만두 고르기 (내 정보 [만두 바꾸기] 창) → 저장 후 상단 만두도 바로 바뀌게 세션 회원 정보 새로 읽음 */
    @PostMapping("/settings/avatar")
    public String avatar(@org.springframework.web.bind.annotation.RequestParam(required = false) Integer avatarNo,
                         HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes ra) {
        String id = SessionKeys.loginId(session);
        if (id == null) return "redirect:/login";
        if (profile.setAvatar(id, avatarNo)) {
            SessionKeys.refreshMember(data, session);
            ra.addAttribute("msg", "내 만두를 바꿨어요");
        }
        return "redirect:/settings";
    }

    @PostMapping("/settings/profile/leave")
    public String leave(@RequestParam(required = false) String password, HttpSession session, RedirectAttributes ra) {
        ProfileService.Result r = profile.withdraw(SessionKeys.loginId(session), password);
        if (!r.success()) {
            ra.addFlashAttribute("leaveError", r.error());
            return "redirect:/settings/profile";
        }
        session.invalidate();
        ra.addFlashAttribute("leaveDone", true);          // 로그인 화면에 "탈퇴가 완료되었습니다" 창
        return "redirect:/login";
    }
}
