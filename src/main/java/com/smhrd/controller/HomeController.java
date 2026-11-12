package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.BodyCompDto;
import com.smhrd.service.PageDataService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 폴더 없이 views 바로 아래 있는 화면: 홈 · 목표 리포트 · 내 정보 · 무료·유료 안내
 * 화면: views/home.jsp, report.jsp, settings.jsp, plan.jsp
 */
@Controller
public class HomeController {

    private final PageDataService data;

    public HomeController(PageDataService data) {
        this.data = data;
    }

    /** S-05 홈 */
    @GetMapping("/home")
    public String home(HttpSession session, Model model) {
        model.addAttribute("h", data.home(loginId(session)));
        return "home";
    }

    @GetMapping("/dashboard")
    public String dashboard() { return "redirect:/home"; }

    /** S-13 목표 리포트 */
    @GetMapping("/report")
    public String report(HttpSession session, Model model) {
        String id = loginId(session);
        List<BodyCompDto> history = data.bodyHistory(id);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("M/d");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0; i--) { // 오래된 순으로
            BodyCompDto b = history.get(i);
            rows.add(Map.of("d", b.inputDate.format(f), "w", b.weight));
        }
        model.addAttribute("goal", data.goal(id));
        model.addAttribute("history", history);
        model.addAttribute("chartRows", rows);
        model.addAttribute("checks", data.goalChecks(id));
        model.addAttribute("summary", data.chatSummary(id));
        return "report";
    }

    /** S-14 내 정보 */
    @GetMapping("/settings")
    public String settings(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("goal", data.goal(id));
        model.addAttribute("profile", data.profile(id));
        model.addAttribute("inquiries", data.myInquiries(id));
        List<BodyCompDto> body = data.bodyHistory(id);   // 최신순 → 첫 번째가 최근 측정
        model.addAttribute("lastBody", body.isEmpty() ? null : body.get(0));
        return "settings";
    }

    /** S-15 무료·유료 안내 */
    @GetMapping("/plan")
    public String plan() { return "plan"; }
}
