package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.isAdmin;
import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.AdminMemberDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.dto.InquiryDto;
import com.smhrd.service.AdminMemberService;
import com.smhrd.service.ChallengeService;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 관리자: 문의 관리, 챌린지 관리(11/17), 회원 관리(11/26) (관리자가 아니면 홈으로 보냄)
 * 화면: views/admin/*.jsp
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final PageDataService data;
    private final RecordService record;
    private final ChallengeService challenge;
    private final AdminMemberService adminMembers;

    public AdminController(PageDataService data, RecordService record, ChallengeService challenge,
                           AdminMemberService adminMembers) {
        this.data = data;
        this.record = record;
        this.challenge = challenge;
        this.adminMembers = adminMembers;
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

    /**
     * 11/17 관리자 챌린지 관리: 왼쪽 목록, 오른쪽 새 챌린지 만들기
     * 12/1 목록을 시작 전(모집 전·모집 중) / 진행 중 / 종료 탭으로 나누고 10개씩 쪽 나누기. 탭을 안 주면 진행 중
     */
    @GetMapping("/challenges")
    public String challenges(@RequestParam(required = false) String tab, @RequestParam(required = false) Integer page,
                             @RequestParam(required = false) Long open, HttpSession session, Model model) {
        if (!isAdmin(data, session)) return "redirect:/home";
        List<ChallengeDto> all = challenge.adminList();
        Map<String, List<ChallengeDto>> byTab = new LinkedHashMap<>();
        byTab.put("wait", new ArrayList<>());
        byTab.put("run", new ArrayList<>());
        byTab.put("end", new ArrayList<>());
        for (ChallengeDto c : all)
            byTab.get("RUNNING".equals(c.phase) ? "run" : "ENDED".equals(c.phase) ? "end" : "wait").add(c);
        String t = tab != null && byTab.containsKey(tab) ? tab : "run";
        List<ChallengeDto> list = byTab.get(t);
        int size = 10, pages = Math.max(1, (list.size() + size - 1) / size);
        int p = Math.max(1, Math.min(pages, page == null ? 1 : page));
        model.addAttribute("challenges", list.subList((p - 1) * size, Math.min(list.size(), p * size)));
        model.addAttribute("tab", t);
        model.addAttribute("page", p);
        model.addAttribute("pages", pages);
        model.addAttribute("total", all.size());
        model.addAttribute("tabTotal", list.size());
        model.addAttribute("cntWait", byTab.get("wait").size());
        model.addAttribute("cntRun", byTab.get("run").size());
        model.addAttribute("cntEnd", byTab.get("end").size());
        if (open != null) {                      // 12/1 챌린지를 누르면 그 줄 아래에 참여자 목록
            model.addAttribute("open", open);
            model.addAttribute("people", challenge.adminPeople(open));
        }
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
        ra.addAttribute("tab", "wait");   // 12/1 새 챌린지는 시작 전 탭에 보임
        return "redirect:/admin/challenges";
    }

    /** 11/26 회원 관리: 회원 목록 (10명씩). 12/1 아이디를 누르면 회원 상세로 (예전 open= 펼치기 주소는 상세로 보냄) */
    @GetMapping("/members")
    public String members(@RequestParam(required = false) String open, @RequestParam(required = false) Integer page,
                          HttpSession session, Model model, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        if (open != null && !open.isBlank()) {
            ra.addAttribute("id", open);
            return "redirect:/admin/members/detail";
        }
        List<AdminMemberDto.Row> all = adminMembers.rows();
        int size = 10, pages = Math.max(1, (all.size() + size - 1) / size);
        int p = Math.max(1, Math.min(pages, page == null ? 1 : page));
        model.addAttribute("members", all.subList((p - 1) * size, Math.min(all.size(), p * size)));
        model.addAttribute("total", all.size());
        model.addAttribute("page", p);
        model.addAttribute("pages", pages);
        return "admin/members";
    }

    /** 12/1 멘토 피드백 1번: 회원 상세(기본 정보·목표·30일 기록·챌린지·문의·히스토리). 읽기만 한다 */
    @GetMapping("/members/detail")
    public String memberDetail(@RequestParam(required = false) String id, @RequestParam(required = false) Integer page,
                               HttpSession session, Model model, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        Map<String, Object> d = adminMembers.detail(id);
        if (d == null) {
            ra.addAttribute("msg", "회원을 찾을 수 없어요");
            return "redirect:/admin/members";
        }
        model.addAttribute("d", d);
        model.addAttribute("page", page);   // [‹ 회원 관리]로 돌아갈 쪽
        return "admin/member-detail";
    }

    /** 11/17 챌린지 삭제 (참여 기록·한마디 포함) */
    @PostMapping("/challenges/delete")
    public String deleteChallenge(@RequestParam Long id, @RequestParam(required = false) String tab,
                                  @RequestParam(required = false) Integer page, HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        String title = challenge.deleteBeforeStart(id);
        ra.addAttribute("msg", title == null ? "이미 지워진 챌린지예요" : "'" + title + "' 챌린지를 삭제했어요");
        if (tab != null) ra.addAttribute("tab", tab);    // 12/1 보던 탭·쪽으로 돌아감
        if (page != null) ra.addAttribute("page", page);
        return "redirect:/admin/challenges";
    }

    /** 12/1 진행 중·종료 챌린지 숨기기 / 되살리기 (삭제 대신). 시작 전 챌린지만 삭제 가능 */
    @PostMapping("/challenges/hide")
    public String hideChallenge(@RequestParam Long id, @RequestParam(required = false) String undo,
                                @RequestParam(required = false) String tab, @RequestParam(required = false) Integer page,
                                HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(data, session)) return "redirect:/home";
        boolean back = "1".equals(undo);
        String title = back ? challenge.unhide(id) : challenge.hide(id);
        ra.addAttribute("msg", title == null ? "없는 챌린지예요"
                : "'" + title + "' 챌린지를 " + (back ? "다시 보이게 했어요" : "숨겼어요. 참여 기록과 뱃지는 남아요"));
        if (tab != null) ra.addAttribute("tab", tab);
        if (page != null) ra.addAttribute("page", page);
        return "redirect:/admin/challenges";
    }
}
