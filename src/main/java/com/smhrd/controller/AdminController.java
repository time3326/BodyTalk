package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.isAdmin;
import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.InquiryDto;
import com.smhrd.service.ChallengeService;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * 관리자: 문의 관리, 챌린지 관리(11/17) (관리자가 아니면 홈으로 보냄)
 * 화면: views/admin/*.jsp
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final PageDataService data;
    private final RecordService record;
    private final ChallengeService challenge;

    public AdminController(PageDataService data, RecordService record, ChallengeService challenge) {
        this.data = data;
        this.record = record;
        this.challenge = challenge;
    }

    /** S-26 관리자 문의 관리. id를 주면 오른쪽에 그 문의를 연다 */
    @GetMapping("/inquiries")
    public String inquiries(@RequestParam(required = false) Long id, HttpSession session, Model model) {
        if (!isAdmin(data, session)) return "redirect:/home";
        List<InquiryDto> all = data.allInquiries();
        InquiryDto sel = id != null ? data.inquiry(id)
                : all.stream().filter(q -> !q.done()).findFirst().orElse(null);
        model.addAttribute("inquiries", all);
        model.addAttribute("sel", sel);
        return "admin/inquiries";
    }

    @PostMapping("/inquiries/answer")
    public String answer(@RequestParam Long id, @RequestParam String answer,
                         HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        record.answerInquiry(id, answer, loginId(session));
        ra.addAttribute("id", id);
        ra.addAttribute("msg", "답변을 등록했어요");
        return "redirect:/admin/inquiries";
    }

    /** 11/17 관리자 챌린지 관리: 왼쪽 전체 목록, 오른쪽 새 챌린지 만들기 */
    @GetMapping("/challenges")
    public String challenges(HttpSession session, Model model) {
        if (!isAdmin(data, session)) return "redirect:/home";
        model.addAttribute("challenges", challenge.adminList());
        return "admin/challenges";
    }

    @PostMapping("/challenges")
    public String createChallenge(@RequestParam Map<String, String> form,
                                  HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        List<String> errors = challenge.create(form, loginId(session));
        if (!errors.isEmpty()) {
            ra.addFlashAttribute("errors", errors);
            ra.addFlashAttribute("form", form);   // 입력한 값 다시 채움
            return "redirect:/admin/challenges";
        }
        ra.addAttribute("msg", "챌린지를 만들었어요");
        return "redirect:/admin/challenges";
    }

    /** 11/17 챌린지 삭제 (참여 기록·한마디 포함) */
    @PostMapping("/challenges/delete")
    public String deleteChallenge(@RequestParam Long id, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        String title = challenge.delete(id);
        ra.addAttribute("msg", title == null ? "이미 지워진 챌린지예요" : "'" + title + "' 챌린지를 삭제했어요");
        return "redirect:/admin/challenges";
    }
}
