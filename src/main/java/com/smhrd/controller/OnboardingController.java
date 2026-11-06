package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

/**
 * 가입 직후 입력: 복용 약 → 목표 → 생활 패턴
 * 화면: views/onboarding/*.jsp
 */
@Controller
@RequestMapping("/onboarding")
public class OnboardingController {

    private final PageDataService data;
    private final RecordService record;

    public OnboardingController(PageDataService data, RecordService record) {
        this.data = data;
        this.record = record;
    }

    /** S-20 건강 정보 (선택) */
    @GetMapping("/health")
    public String health() { return "onboarding/health"; }

    @PostMapping("/health")
    public String healthSubmit(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String error = record.saveHealth(loginId(session), form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            return "redirect:/onboarding/health";
        }
        return "redirect:/onboarding/goal";
    }

    /** S-03 목표 설정 1/2 */
    @GetMapping("/goal")
    public String goal(HttpSession session, Model model) {
        model.addAttribute("goal", data.goal(loginId(session)));
        return "onboarding/goal";
    }

    @PostMapping("/goal")
    public String goalSubmit(@RequestParam Map<String, String> form, HttpSession session) {
        // member_goal.start_weight는 필수인데, 가입 직후엔 체성분 기록이 없다.
        // 그래서 기록이 없으면 세션에 두었다가 첫 체성분을 저장할 때(RecordController) 같이 저장한다.
        if (!record.saveGoal(loginId(session), form)) session.setAttribute(SessionKeys.PENDING_GOAL, new HashMap<>(form));
        return "redirect:/onboarding/routine";
    }

    /** S-04 목표 설정 2/2 */
    @GetMapping("/routine")
    public String routine(HttpSession session, Model model) {
        model.addAttribute("profile", data.profile(loginId(session)));
        return "onboarding/routine";
    }

    @PostMapping("/routine")
    public String routineSubmit(@RequestParam Map<String, String> form, HttpSession session) {
        record.saveProfile(loginId(session), form);
        return "redirect:/record/body";
    }
}
