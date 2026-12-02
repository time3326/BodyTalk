package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.ChallengeCardDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.service.ChallengeService;
import com.smhrd.service.DailyService;
import com.smhrd.service.PageDataService;
import com.smhrd.service.ProfileService;
import com.smhrd.service.StampService;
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
 * 챌린지: 목록 · 상세 · 참여/그만두기 · 한마디 · 달성 카드 · 데일리 도장판(12/2)
 * 화면: views/challenge/*.jsp
 */
@Controller
@RequestMapping("/challenge")
public class ChallengeController {

    private final ChallengeService challenge;
    private final DailyService daily;
    private final StampService stamp;
    private final ProfileService profile;
    private final PageDataService data;

    public ChallengeController(ChallengeService challenge, DailyService daily, StampService stamp,
                               ProfileService profile, PageDataService data) {
        this.challenge = challenge;
        this.daily = daily;
        this.stamp = stamp;
        this.profile = profile;
        this.data = data;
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
        model.addAttribute("stamp", stamp.view(loginId(session)));   // 12/2 데일리 도장판 카드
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

    // ---------- 12/2 데일리 도장판 ----------

    /** 도장판 (시작 전이면 시작일 고르기) */
    @GetMapping("/daily")
    public String daily(HttpSession session, Model model) {
        model.addAttribute("s", stamp.view(loginId(session)));
        return "challenge/daily";
    }

    /** 시작일 정하기 (12/2: 날짜 누르면 바로 시작, 오늘 이후 아무 날). 진행 중·시작 전 판이 있으면 못 바꿈 */
    @PostMapping("/daily/start")
    public String dailyStart(@RequestParam(required = false) String date, HttpSession session, RedirectAttributes ra) {
        LocalDate d;
        try { d = LocalDate.parse(date); } catch (Exception e) { d = null; }
        String error = stamp.start(loginId(session), d);
        if (error != null) ra.addFlashAttribute("error", error);
        else ra.addAttribute("msg", "도장판을 시작했어요");
        return "redirect:/challenge/daily";
    }

    /** 12/2 찍을 만두 바꾸기 = 이 판의 도장 만두만 (위 메뉴 프로필 만두는 그대로, 지난 도장도 그대로) */
    @PostMapping("/daily/avatar")
    public String dailyAvatar(@RequestParam(required = false) Integer avatarNo, HttpSession session, RedirectAttributes ra) {
        if (stamp.setStampAvatar(loginId(session), avatarNo))
            ra.addFlashAttribute("info", "도장 만두만 바뀌었어요 · 위 메뉴 내 만두는 그대로예요");
        return "redirect:/challenge/daily";
    }

    /** 12/2 10·20·30번째 도장에 스페셜 만두 붙이기 */
    @PostMapping("/daily/special")
    public String dailySpecial(@RequestParam(required = false) Integer order, @RequestParam(required = false) Integer sp,
                               HttpSession session, RedirectAttributes ra) {
        String error = stamp.pickSpecial(loginId(session), order, sp);
        if (error != null) ra.addFlashAttribute("error", error);
        else ra.addFlashAttribute("spJust", order);
        return "redirect:/challenge/daily";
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
