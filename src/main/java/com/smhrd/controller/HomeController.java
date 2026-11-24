package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.BodyCompDto;
import com.smhrd.dto.ChallengeDto;
import com.smhrd.dto.GoalDto;
import com.smhrd.dto.MemberDto;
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
        GoalDto goal = data.goal(id);
        model.addAttribute("goal", goal);
        model.addAttribute("history", history);
        MemberDto me = data.member(id);
        model.addAttribute("bodyBars", bodyBars(goal, history, me == null ? null : me.gender));   // 11/24 체성분 변화 막대
        model.addAttribute("chartRows", rows);
        return "report";
    }

    /**
     * 11/24 목표 리포트 '체성분 변화' 막대 (시작 → 현재 → 목표). 기준 = 목표 시작 값(member_goal) → 최근 체성분 기록.
     *  - 체중: 목표 체중까지 몇 % 왔는지. 탄탄한 몸은 목표 체중이 없어서 (시작 체중 − 체지방량) ÷ (1 − 목표 체지방률)로 계산.
     *    목표 체중이 시작 체중 이상이면 '지킬 선' 막대 (늘면 주황)
     *  - 체지방량: DB에 목표 칸이 없어서 목표 체중 × 목표 체지방률로 계산. 이미 목표 이하면 '지킬 선' 막대
     *    목표 체지방률 = 탄탄한 몸은 고른 값, 체중 감량은 목표 화면 추천 카드 값(여 23% · 남 15%)
     *  - 골격근량: 늘리기보다 '줄지 않기' → 시작 값을 지킬 선으로
     * 목표 시작 후 체성분 기록이 없으면 빈 목록 (화면에서 "기록하면 보여요")
     */
    private static List<Map<String, Object>> bodyBars(GoalDto g, List<BodyCompDto> history, String gender) {
        List<Map<String, Object>> bars = new ArrayList<>();
        if (g == null || history.isEmpty() || g.startDate == null) return bars;
        BodyCompDto now = history.get(0);                       // 최신순 목록의 첫 번째
        if (now.inputDate == null || now.inputDate.isBefore(g.startDate)) return bars;
        boolean muscleGoal = g.muscleGoal();
        // 목표에 시작 체지방량·골격근량이 없으면 목표 시작일 당일·직전 기록(없으면 가장 오래된 기록)으로
        BodyCompDto startRec = history.get(history.size() - 1);
        for (BodyCompDto b : history) {
            if (b.inputDate != null && !b.inputDate.isAfter(g.startDate)) { startRec = b; break; }
        }

        Double sw = g.startWeight;
        Double sf = g.startFatRate != null && sw != null ? Double.valueOf(round1(sw * g.startFatRate / 100)) : startRec.bodyFatMass;
        // 목표 체지방률: 탄탄한 몸은 고른 값(아직 모르면 추천 값), 체중 감량은 추천 카드 값(여 23% · 남 15%)
        double rate = muscleGoal && g.targetFatRate != null ? g.targetFatRate : ("M".equals(gender) ? 15.0 : 23.0);
        // 목표 체중: 체중 감량은 고른 값, 탄탄한 몸은 지방 아닌 무게는 그대로 두고 체지방률만 목표까지 내렸을 때 체중
        Double tw = !muscleGoal ? g.targetWeight
                : (sw != null && sf != null ? Double.valueOf(round1((sw - sf) / (1 - rate / 100))) : null);
        if (sw != null && now.weight != null) {
            if (tw != null && tw < sw) bars.add(goalBar("체중", sw, now.weight, tw));
            else bars.add(keepBar("체중", tw != null ? tw : sw, now.weight, false));   // 목표 = 지금 체중 유지
        }
        if (sf != null && now.bodyFatMass != null) {
            Double tf = tw == null ? null : round1(tw * rate / 100);
            if (tf != null && tf < sf) bars.add(goalBar("체지방량", sf, now.bodyFatMass, tf));
            else bars.add(keepBar("체지방량", sf, now.bodyFatMass, false));            // 이미 목표 이하 → 늘지 않기
        }
        Double sm = g.startMuscle != null ? g.startMuscle : startRec.skeletalMuscle;
        if (sm != null && now.skeletalMuscle != null) bars.add(keepBar("골격근량", sm, now.skeletalMuscle, true));
        return bars;
    }

    private static Map<String, Object> base(String name, double start, double now) {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("name", name);
        m.put("start", String.format("%.1f", start));
        m.put("now", String.format("%.1f", now));
        double d = round1(now - start);
        m.put("change", (d > 0 ? "+" : d < 0 ? "−" : "") + String.format("%.1f", Math.abs(d)) + "kg");
        return m;
    }

    private static Map<String, Object> goalBar(String name, double start, double now, double target) {
        Map<String, Object> m = base(name, start, now);
        int pct = (int) Math.round((start - now) / (start - target) * 100);
        pct = Math.max(0, Math.min(100, pct));
        m.put("kind", "goal");
        m.put("target", String.format("%.1f", target));
        m.put("pct", pct);
        m.put("labelPos", Math.max(14, Math.min(86, pct)));   // 가운데 글자가 양 끝 글자와 겹치지 않게
        return m;
    }

    /** 지킬 선 막대: 시작(또는 목표) 값에 점선, 지금 위치 표시. downIsBad=true면 줄면 주황(골격근량), false면 늘면 주황 */
    private static Map<String, Object> keepBar(String name, double line, double now, boolean downIsBad) {
        Map<String, Object> m = base(name, line, now);
        double lo = line - 1.5, hi = line + 1.5;
        boolean ok = downIsBad ? now >= line : now <= line;
        m.put("kind", "keep");
        m.put("ok", ok);
        m.put("state", ok ? "지키는 중" : (downIsBad ? "줄었어요" : "늘었어요"));
        m.put("linePos", pos(line, lo, hi));
        m.put("nowPos", pos(now, lo, hi));
        m.put("fillLeft", Math.min(pos(line, lo, hi), pos(now, lo, hi)));
        m.put("fillWidth", Math.abs(pos(now, lo, hi) - pos(line, lo, hi)));
        return m;
    }

    private static double pos(double v, double lo, double hi) { return Math.max(0, Math.min(100, (v - lo) / (hi - lo) * 100)); }

    private static double round1(double v) { return Math.round(v * 10) / 10.0; }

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
