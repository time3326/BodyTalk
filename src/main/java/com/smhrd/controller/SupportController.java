package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.InquiryDto;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * 고객센터: 문의 목록 · 쓰기 · 상세
 * 화면: views/support/*.jsp
 */
@Controller
@RequestMapping("/support")
public class SupportController {

    private final PageDataService data;
    private final RecordService record;

    public SupportController(PageDataService data, RecordService record) {
        this.data = data;
        this.record = record;
    }

    /** S-23 문의 목록 */
    @GetMapping
    public String list(HttpSession session, Model model) {
        model.addAttribute("inquiries", data.myInquiries(loginId(session)));
        return "support/list";
    }

    /** S-24 문의 작성 */
    @GetMapping("/new")
    public String newForm() { return "support/new"; }

    @PostMapping("/new")
    public String newSubmit(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String error = record.saveInquiry(loginId(session), form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            return "redirect:/support/new";
        }
        ra.addAttribute("msg", "문의가 접수됐어요");
        return "redirect:/support";
    }

    /** S-25 문의 상세 */
    @GetMapping("/detail")
    public String detail(@RequestParam Long id, HttpSession session, Model model) {
        InquiryDto q = data.inquiry(id);
        if (q != null && !q.memberId.equals(loginId(session)) && !SessionKeys.isAdmin(data, session)) q = null; // 남의 문의는 안 보임
        model.addAttribute("q", q);
        return "support/detail";
    }
}
