package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.BodyCompDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.service.ChallengeService;
import com.smhrd.service.DailyService;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
    private final DailyService daily;
    private final ChallengeService challenges;
    private final RecordService record;

    public HomeController(PageDataService data, DailyService daily, ChallengeService challenges, RecordService record) {
        this.data = data;
        this.daily = daily;
        this.challenges = challenges;
        this.record = record;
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

    /** S-14 내 정보 (11/23 새 배치: 맞춤 코칭 정보 · 지난 기록 캘린더 · 챌린지 기록 · 카드 모음집 · 뱃지) */
    @GetMapping("/settings")
    public String settings(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("goal", data.goal(id));
        model.addAttribute("profile", data.profile(id));
        model.addAttribute("calJson", data.calendarJson(id));      // 기록한 모든 날짜 (식단·운동·체성분)
        model.addAttribute("daily", daily.view(id));                // 데일리: 연속 일수 · 배지 · 모은 카드
        Map<String, List<ChallengeDto>> ch = challenges.list(id);
        List<ChallengeDto> done = ch.get("done");                   // 달성 + 실패, 끝난 날 늦은 순
        model.addAttribute("chOn", ch.get("joined"));               // 진행 중 (데일리 제외)
        model.addAttribute("chDone", done);
        model.addAttribute("chAchieved", done.stream().filter(c -> "ACHIEVED".equals(c.myStatus)).toList());
        model.addAttribute("chFailed", done.stream().filter(c -> "FAILED".equals(c.myStatus)).count());
        return "settings";
    }

    /** 11/23 내 정보에서 코칭 제약(못 먹는 음식·못 하는 운동) 추가. AI 코치 화면과 같은 저장(member_preference) */
    @PostMapping("/settings/preference/add")
    public String preferenceAdd(@RequestParam String type, @RequestParam String item,
                                HttpSession session, RedirectAttributes ra) {
        String error = record.addPreference(loginId(session), type, item);
        if (error != null) ra.addAttribute("msg", error);
        ra.addAttribute("edit", "cx");   // 돌아와서도 고치는 칸이 열려 있게
        return "redirect:/settings";
    }

    /** 11/23 내 정보에서 코칭 제약 하나 삭제 */
    @PostMapping("/settings/preference/remove")
    public String preferenceRemove(@RequestParam String type, @RequestParam String item,
                                   HttpSession session, RedirectAttributes ra) {
        record.removePreference(loginId(session), type, item);
        ra.addAttribute("edit", "cx");
        return "redirect:/settings";
    }

    /** S-15 무료·유료 안내 */
    @GetMapping("/plan")
    public String plan() { return "plan"; }
}
