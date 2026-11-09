package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.CoachItemDto;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 코치: 코칭 시작 4단계 · 코치 대화 · 약 복용 중 코칭
 * 화면: views/coach/*.jsp
 */
@Controller
@RequestMapping("/coach")
public class CoachController {

    private final PageDataService data;
    private final RecordService record;

    public CoachController(PageDataService data, RecordService record) {
        this.data = data;
        this.record = record;
    }

    private static <T> T first(List<T> list) { return list.isEmpty() ? null : list.get(0); }

    /** 최근 체성분(last)과 목표(goal)를 화면에 넣기 */
    private void addBodyAndGoal(String id, Model model) {
        model.addAttribute("last", first(data.bodyHistory(id)));
        model.addAttribute("goal", data.goal(id));
    }

    // ---------- 코칭 시작 ----------

    /** S-16 코칭 시작 */
    @GetMapping("/start")
    public String start(HttpSession session, Model model) {
        addBodyAndGoal(loginId(session), model);
        return "coach/start";
    }

    /** S-17 평소 식단·운동 입력 */
    @GetMapping("/start/routine")
    public String startRoutine(HttpSession session, Model model) {
        List<CoachItemDto> routine = data.routine(loginId(session));
        Map<String, CoachItemDto> meals = new HashMap<>();
        routine.stream().filter(r -> "식단".equals(r.group)).forEach(r -> meals.put(r.tag, r));
        Set<String> ex = routine.stream().filter(r -> "운동".equals(r.group)).map(r -> r.content).collect(Collectors.toSet());
        model.addAttribute("routineMeals", meals);
        model.addAttribute("routineEx", ex);
        model.addAttribute("catalog", data.exerciseCatalog());
        return "coach/start-routine";
    }

    @PostMapping("/start/routine")
    public String startRoutineSubmit(@RequestParam(required = false) List<Long> exerciseId, HttpSession session) {
        record.saveRoutineExercises(loginId(session), exerciseId);
        // TODO(AI): FastAPI로 보완 추천 요청 → 결과를 coach_item(kind=SUGGEST)에 저장
        return "redirect:/coach/start/suggest";
    }

    /** S-18 보완 추천 */
    @GetMapping("/start/suggest")
    public String startSuggest(HttpSession session, Model model) {
        String id = loginId(session);
        addBodyAndGoal(id, model);
        List<CoachItemDto> s = data.suggestions(id);
        model.addAttribute("suggestMeal", s.stream().filter(i -> "식단".equals(i.group)).toList());
        model.addAttribute("suggestEx", s.stream().filter(i -> "운동".equals(i.group)).toList());
        return "coach/start-suggest";
    }

    /** S-19 기본 추천 */
    @GetMapping("/start/basic")
    public String startBasic(HttpSession session, Model model) {
        String id = loginId(session);
        addBodyAndGoal(id, model);
        List<CoachItemDto> s = data.basicPlan(id);
        model.addAttribute("basicMeal", s.stream().filter(i -> "식단".equals(i.group)).toList());
        model.addAttribute("basicEx", s.stream().filter(i -> "운동".equals(i.group)).toList());
        return "coach/start-basic";
    }

    // ---------- 코치 대화 ----------

    /** S-12 AI 코치 */
    @GetMapping
    public String chat(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("chats", data.chatToday(id));
        model.addAttribute("plan", data.todayPlan(id));
        model.addAttribute("memory", data.coachMemory(id));
        return "coach/chat";
    }

    @PostMapping("/send")
    public String send(@RequestParam String message, @RequestParam(required = false) String mode,
                       HttpSession session, RedirectAttributes ra) {
        if (!message.isBlank() && !record.saveQuestion(loginId(session), message.trim())) {
            ra.addAttribute("msg", "오늘 질문을 모두 썼어요. 내일 다시 물어봐 주세요");
        }
        return "medication".equals(mode) ? "redirect:/coach/medication" : "redirect:/coach";
    }

    /** S-21 약 복용 중 AI 코칭 */
    @GetMapping("/medication")
    public String medication(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("chats", data.chatToday(id));
        model.addAttribute("refs", data.medicationRefs(id));
        model.addAttribute("h", data.home(id));
        return "coach/medication";
    }
}
