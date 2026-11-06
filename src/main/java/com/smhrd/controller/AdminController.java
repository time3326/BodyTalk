package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.isAdmin;
import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.InquiryDto;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 관리자: 문의 관리 (관리자가 아니면 홈으로 보냄)
 * 화면: views/admin/*.jsp
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final PageDataService data;
    private final RecordService record;

    public AdminController(PageDataService data, RecordService record) {
        this.data = data;
        this.record = record;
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
}
