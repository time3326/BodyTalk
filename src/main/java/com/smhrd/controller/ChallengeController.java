package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.ChallengeCardDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.service.ChallengeService;
import com.smhrd.service.DailyService;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 챌린지: 목록 · 상세 · 참여/그만두기 · 한마디 · 달성 카드 · 데일리 기록 챌린지
 * 화면: views/challenge/*.jsp
 */
@Controller
@RequestMapping("/challenge")
public class ChallengeController {

    private final ChallengeService challenge;
    private final DailyService daily;

    public ChallengeController(ChallengeService challenge, DailyService daily) {
        this.challenge = challenge;
        this.daily = daily;
    }

    /** 챌린지 목록 */
    @GetMapping
    public String list(HttpSession session, Model model) {
        Map<String, List<ChallengeDto>> r = challenge.list(loginId(session));
        model.addAttribute("joined", r.get("joined"));
        model.addAttribute("open", r.get("open"));
        model.addAttribute("recruitCount", r.get("open").stream().filter(ChallengeDto::isRecruit).count());
        model.addAttribute("runningCount", r.get("open").stream().filter(c -> "RUNNING".equals(c.phase)).count());
        model.addAttribute("done", r.get("done"));
        // 11/24 목록 맨 위 축하 띠: 끝난 날부터 7일 안에 달성한 챌린지 중 가장 최근 것 (닫기는 브라우저에 기억)
        LocalDate today = LocalDate.now();
        ChallengeCardDto hero = r.get("done").stream()
            .filter(c -> "ACHIEVED".equals(c.myStatus) && c.endDate != null && !c.endDate.plusDays(7).isBefore(today))
            .findFirst()
            .map(c -> challenge.card(c.id, loginId(session)))
            .orElse(null);
        model.addAttribute("hero", hero);
        model.addAttribute("daily", daily.view(loginId(session)));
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

    /** 참여 신청 (모집중일 때만) */
    @PostMapping("/join")
    public String join(@RequestParam Long id, HttpSession session, RedirectAttributes ra) {
        String error = challenge.join(id, loginId(session));
        if (error != null) ra.addFlashAttribute("error", error);
        else ra.addAttribute("msg", "참여 신청이 완료됐어요");
        ra.addAttribute("id", id);
        return "redirect:/challenge/detail";
    }

    /** 그만두기 (모집중이면 '참여 신청 취소') */
    @PostMapping("/quit")
    public String quit(@RequestParam Long id, HttpSession session, RedirectAttributes ra) {
        challenge.quit(id, loginId(session));
        ra.addAttribute("msg", "챌린지를 그만뒀어요");
        return "redirect:/challenge";
    }

    /** 한마디 남기기. 금지어에 걸리면 저장하지 않고, 쓴 글과 걸린 항목을 한마디 칸 아래에 보여 줌 */
    @PostMapping("/comment")
    public String comment(@RequestParam Long id, @RequestParam(required = false) String content,
                          HttpSession session, RedirectAttributes ra) {
        List<String> errors = challenge.comment(id, loginId(session), content);
        if (!errors.isEmpty()) {
            ra.addFlashAttribute("commentErrors", errors);
            ra.addFlashAttribute("commentText", content);
        }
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

    // ---------- 데일리 기록 챌린지 ----------

    /** 데일리 상세 */
    @GetMapping("/daily")
    public String daily(HttpSession session, Model model) {
        model.addAttribute("d", daily.view(loginId(session)));
        return "challenge/daily";
    }

    /** 오늘 인증하기 (TODO 다음 단계: 인증 카드 화면으로 보내기) */
    @PostMapping("/daily/check")
    public String dailyCheck(HttpSession session, RedirectAttributes ra) {
        String error;
        try {
            error = daily.check(loginId(session));
        } catch (DataIntegrityViolationException e) { // 같은 날 두 번 눌림
            error = "오늘은 이미 인증했어요";
        }
        if (error != null) ra.addFlashAttribute("error", error);
        else ra.addAttribute("msg", "오늘 인증했어요");
        return "redirect:/challenge/daily";
    }
}
