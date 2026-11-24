package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * 가입 직후 입력: 복용 약 → 목표 → 생활 패턴
 * 내 정보에서 들어올 때는 주소 뒤에 ?mode=edit 를 붙여서 "그 항목만" 수정하고 /settings 로 돌아간다.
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

    /** 내 정보에서 수정하러 온 경우인지 (화면 form의 hidden name="mode" 값) */
    private static boolean isEdit(String mode) { return "edit".equals(mode); }

    /** S-20 건강 정보 (선택) */
    @GetMapping("/health")
    public String health() { return "onboarding/health"; }

    @PostMapping("/health")
    public String healthSubmit(@RequestParam Map<String, String> form,
                               @RequestParam(required = false) String mode,
                               HttpSession session, RedirectAttributes ra) {
        boolean edit = isEdit(mode);
        String error = record.saveHealth(loginId(session), form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            if (edit) ra.addAttribute("mode", "edit");   // 오류로 돌아와도 수정 모드 유지
            return "redirect:/onboarding/health";
        }
        SessionKeys.refreshMember(data, session);         // 세션의 회원 정보(복용약)도 새로 고침
        if (edit) {
            ra.addAttribute("msg", "복용 약 정보를 저장했어요");
            return "redirect:/settings";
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
    public String goalSubmit(@RequestParam Map<String, String> form,
                             @RequestParam(required = false) String mode,
                             @RequestParam(required = false) String back,
                             HttpSession session, RedirectAttributes ra) {
        record.saveGoal(loginId(session), form);
        if (isEdit(mode) && "report".equals(back)) return "redirect:/report";   // 11/24 목표 리포트 [목표 변경]에서 왔으면 리포트로
        if (isEdit(mode)) {
            ra.addAttribute("msg", "목표를 저장했어요");
            return "redirect:/settings";
        }
        return "redirect:/onboarding/routine";
    }

    /** S-04 목표 설정 2/2 */
    @GetMapping("/routine")
    public String routine(HttpSession session, Model model) {
        model.addAttribute("profile", data.profile(loginId(session)));
        return "onboarding/routine";
    }

    @PostMapping("/routine")
    public String routineSubmit(@RequestParam Map<String, String> form,
                                @RequestParam(required = false) String mode,
                                HttpSession session, RedirectAttributes ra) {
        record.saveProfile(loginId(session), form);
        if (isEdit(mode)) {
            ra.addAttribute("msg", "생활 패턴을 저장했어요");
            return "redirect:/settings";
        }
        return "redirect:/onboarding/done";
    }

    /** 회원가입 완료 (11/11 추가): 입력한 목표·생활 패턴·복용 약을 보여 주고 홈으로 보냄. me는 GlobalModel이 넣음 */
    @GetMapping("/done")
    public String done(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("goal", data.goal(id));
        model.addAttribute("profile", data.profile(id));
        return "onboarding/done";
    }
}
