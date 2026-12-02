package com.smhrd.controller;

import com.smhrd.service.ProfileService;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/**
 * 12/2 아이디·비밀번호 찾기 (로그인 화면 오른쪽 링크). 이메일·문자 인증이 없어서 생년월일로 본인을 확인한다.
 * 아이디 찾기: 닉네임 + 생년월일 → 가린 아이디(앞 2글자만)
 * 비밀번호 찾기: 아이디 + 생년월일 확인 → 같은 화면에서 새 비밀번호(숫자 8자리) 설정
 * 틀린 시도는 세션당 5번까지. 화면: views/auth/find.jsp
 */
@Controller
@RequestMapping("/find")
public class FindController {

    private static final String PW_OK = "findPwOk";        // 생년월일 확인이 끝난 아이디
    private static final String TRIES = "findTries";       // 틀린 횟수
    private static final int MAX_TRIES = 5;

    private final ProfileService profile;

    public FindController(ProfileService profile) { this.profile = profile; }

    @GetMapping
    public String find(@RequestParam(required = false) String tab, HttpSession session, Model model) {
        model.addAttribute("tab", "pw".equals(tab) ? "pw" : "id");
        model.addAttribute("pwOk", session.getAttribute(PW_OK));
        return "auth/find";
    }

    /** 아이디 찾기 */
    @PostMapping("/id")
    public String findId(@RequestParam String nickname,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
                         HttpSession session, RedirectAttributes ra) {
        ra.addAttribute("tab", "id");
        ra.addFlashAttribute("nickname", nickname);
        ra.addFlashAttribute("birthDate", birthDate);
        if (tooMany(session)) { ra.addFlashAttribute("idError", "확인을 너무 많이 시도했어요. 잠시 뒤에 다시 해 주세요"); return "redirect:/find"; }
        var ids = profile.findIds(nickname, birthDate);
        if (ids.isEmpty()) {
            miss(session);
            ra.addFlashAttribute("idError", "닉네임과 생년월일이 맞는 회원이 없어요");
        } else {
            ra.addFlashAttribute("ids", ids);
        }
        return "redirect:/find";
    }

    /** 비밀번호 찾기 1단계: 아이디 + 생년월일 확인 */
    @PostMapping("/pw")
    public String checkPw(@RequestParam String memberId,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
                          HttpSession session, RedirectAttributes ra) {
        ra.addAttribute("tab", "pw");
        ra.addFlashAttribute("memberId", memberId);
        if (tooMany(session)) { ra.addFlashAttribute("pwError", "확인을 너무 많이 시도했어요. 잠시 뒤에 다시 해 주세요"); return "redirect:/find"; }
        if (profile.checkBirth(memberId, birthDate)) {
            session.setAttribute(PW_OK, memberId.trim());
        } else {
            miss(session);
            ra.addFlashAttribute("pwError", "아이디와 생년월일이 맞지 않아요");
        }
        return "redirect:/find";
    }

    /** 비밀번호 찾기 2단계: 새 비밀번호 저장 → 로그인 화면으로 */
    @PostMapping("/pw/reset")
    public String resetPw(@RequestParam String newPassword, @RequestParam String newPasswordCheck,
                          HttpSession session, RedirectAttributes ra) {
        Object id = session.getAttribute(PW_OK);
        if (id == null) return "redirect:/find?tab=pw";
        String err = profile.resetPassword((String) id, newPassword, newPasswordCheck);
        if (err != null) {
            ra.addAttribute("tab", "pw");
            ra.addFlashAttribute("resetError", err);
            return "redirect:/find";
        }
        session.removeAttribute(PW_OK);
        session.removeAttribute(TRIES);
        ra.addAttribute("msg", "비밀번호를 바꿨어요. 새 비밀번호로 로그인해 주세요");
        return "redirect:/login";
    }

    /** 처음부터 다시 (다른 아이디로) */
    @GetMapping("/pw/cancel")
    public String cancel(HttpSession session) {
        session.removeAttribute(PW_OK);
        return "redirect:/find?tab=pw";
    }

    private boolean tooMany(HttpSession s) {
        Object n = s.getAttribute(TRIES);
        return n != null && (Integer) n >= MAX_TRIES;
    }

    private void miss(HttpSession s) {
        Object n = s.getAttribute(TRIES);
        s.setAttribute(TRIES, n == null ? 1 : (Integer) n + 1);
    }
}
