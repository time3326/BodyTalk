package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.service.AiServerException;
import com.smhrd.service.CoachingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 오늘의 AI 식단·운동 추천 (받기 + 저장). 결과는 홈 화면의 '오늘의 코칭' 카드에 보여 준다.
 * /coaching/today 는 지난 추천을 따로 보고 싶을 때 쓰는 보조 화면 (없애도 됨)
 */
@Controller
@RequestMapping("/coaching")
public class AiCoachingController {

    private final CoachingService coaching;

    public AiCoachingController(CoachingService coaching) {
        this.coaching = coaching;
    }

    @GetMapping("/today")
    public String today(HttpSession session, Model model) {
        model.addAttribute("rec", coaching.today(loginId(session)));
        return "coaching/today";
    }

    /** 추천 받기 → 저장 → 홈으로 (메시지는 주소의 msg로 보냄: 다른 화면과 같은 방식) */
    @PostMapping("/recommend")
    public String recommend(HttpSession session, RedirectAttributes ra) {
        try {
            coaching.recommendAndSave(loginId(session));
            ra.addAttribute("msg", "오늘의 추천을 받았어요");
        } catch (IllegalStateException | AiServerException e) {
            ra.addAttribute("msg", e.getMessage());
        }
        return "redirect:/home";
    }
}
