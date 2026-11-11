package com.smhrd.controller;

import com.smhrd.dto.MemberDto;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 소개 · 로그인 · 로그아웃 · 회원가입
 * 화면: views/index.jsp, views/auth/*.jsp
 */
@Controller
public class AuthController {

    private final RecordService record;
    private final PageDataService data;

    public AuthController(RecordService record, PageDataService data) {
        this.record = record;
        this.data = data;
    }

    /** 첫 소개 화면. 이미 로그인한 회원이 로고 등을 눌러 오면 소개 화면 대신 홈으로 보낸다 (로그인 유지) */
    @GetMapping("/")
    public String index(HttpSession session) {
        if (SessionKeys.loginId(session) != null) {
            return SessionKeys.isAdmin(data, session) ? "redirect:/admin/inquiries" : "redirect:/home";
        }
        return "index";
    }

    /** S-01 로그인 */
    @GetMapping("/login")
    public String login() { return "auth/login"; }

    @PostMapping("/login")
    public String loginSubmit(@RequestParam String memberId, @RequestParam String password,
                              HttpSession session, RedirectAttributes ra) {
        MemberDto m = record.login(memberId, password);
        if (m == null) {
            ra.addFlashAttribute("error", "아이디 또는 비밀번호가 맞지 않아요");
            return "redirect:/login";
        }
        SessionKeys.login(session, m);   // 세션에 아이디 + 회원 정보 저장 → 화면을 옮겨도 유지
        return m.isAdmin() ? "redirect:/admin/inquiries" : "redirect:/home";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    /** S-02 회원가입 */
    @GetMapping("/signup")
    public String signup() { return "auth/signup"; }

    @PostMapping("/signup")
    public String signupSubmit(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String error = record.signup(form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            Map<String, String> keep = new LinkedHashMap<>(form);   // 입력했던 값을 다시 채움 (비밀번호는 빼고)
            keep.remove("password");
            ra.addFlashAttribute("form", keep);
            return "redirect:/signup";
        }
        // 가입하면 바로 로그인된 상태로 다음 화면(건강 정보)으로
        SessionKeys.login(session, data.member(form.get("memberId").trim()));
        return "redirect:/onboarding/health";
    }

    /**
     * 가입 화면 아이디 "중복 확인" 버튼. type=id, value=입력값 (닉네임은 중복 허용이라 검사 안 함)
     * 돌려주는 값(JSON): { "ok": 쓸 수 있으면 true, "message": 화면에 보여 줄 문장 }
     */
    @GetMapping("/signup/check")
    @ResponseBody
    public Map<String, Object> check(@RequestParam String type, @RequestParam(defaultValue = "") String value) {
        String error = record.checkMemberId(value);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", error == null);
        res.put("message", error == null ? "사용할 수 있는 아이디예요" : error);
        return res;
    }
}
