package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.ChallengeCardDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.service.ChallengeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * 챌린지: 목록 · 상세 · 참여/그만두기 · 한마디 · 달성 카드
 * 화면: views/challenge/*.jsp
 */
@Controller
@RequestMapping("/challenge")
public class ChallengeController {

    private final ChallengeService challenge;

    public ChallengeController(ChallengeService challenge) { this.challenge = challenge; }

    /** 챌린지 목록 */
    @GetMapping
    public String list(HttpSession session, Model model) {
        Map<String, List<ChallengeDto>> r = challenge.list(loginId(session));
        model.addAttribute("joined", r.get("joined"));
        model.addAttribute("open", r.get("open"));
        model.addAttribute("done", r.get("done"));
        return "challenge/list";
    }

    /** 챌린지 상세 */
    @GetMapping("/detail")
    public String detail(@RequestParam Long id, HttpSession session, Model model) {
        ChallengeDto c = challenge.detail(id, loginId(session));
        if (c == null) return "redirect:/challenge";
        model.addAttribute("c", c);
        return "challenge/detail";
    }

    /** 참여하기 */
    @PostMapping("/join")
    public String join(@RequestParam Long id, HttpSession session, RedirectAttributes ra) {
        String error = challenge.join(id, loginId(session));
        if (error != null) ra.addFlashAttribute("error", error);
        else ra.addAttribute("msg", "챌린지에 참여했어요");
        ra.addAttribute("id", id);
        return "redirect:/challenge/detail";
    }

    /** 그만두기 */
    @PostMapping("/quit")
    public String quit(@RequestParam Long id, HttpSession session, RedirectAttributes ra) {
        challenge.quit(id, loginId(session));
        ra.addAttribute("msg", "챌린지를 그만뒀어요");
        return "redirect:/challenge";
    }

    /** 한마디 남기기 */
    @PostMapping("/comment")
    public String comment(@RequestParam Long id, @RequestParam(required = false) String content,
                          HttpSession session, RedirectAttributes ra) {
        String error = challenge.comment(id, loginId(session), content);
        if (error != null) ra.addFlashAttribute("error", error);
        ra.addAttribute("id", id);
        return "redirect:/challenge/detail";
    }

    /** 달성 카드 (달성한 챌린지만) */
    @GetMapping("/card")
    public String card(@RequestParam Long id, HttpSession session, Model model) {
        ChallengeCardDto card = challenge.card(id, loginId(session));
        if (card == null) return "redirect:/challenge";
        model.addAttribute("card", card);
        return "challenge/card";
    }
}
