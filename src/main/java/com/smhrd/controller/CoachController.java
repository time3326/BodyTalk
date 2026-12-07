package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.CoachItemDto;
import com.smhrd.service.AiServerException;
import com.smhrd.service.CoachActionService;
import com.smhrd.service.CoachingService;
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
    private final CoachingService coaching;
    private final CoachActionService actions;   // 챗봇 [예]/[아니요] 확인 버튼 처리

    public CoachController(PageDataService data, RecordService record, CoachingService coaching,
                           CoachActionService actions) {
        this.data = data;
        this.record = record;
        this.coaching = coaching;
        this.actions = actions;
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
        model.addAttribute("memory", data.coachMemory(id));
        // 추천에 반영할 제약(못 먹는 음식·못 하는 운동): 홈의 '다시 추천 받기'와 AI 코치 메뉴 모두 이 화면
        model.addAttribute("avoidFoods", data.avoidFoods(id));
        model.addAttribute("avoidExercises", data.avoidExercises(id));
        model.addAttribute("exercisePlace", data.exercisePlace(id));   // 운동 장소: 집/야외/헬스장/모두(기본)
        List<String> todayAvoids = new ArrayList<>(data.todayAvoidFoods(id));   // 11/27 오른쪽 '오늘만 제외' 칸 (오늘 날짜 것만, 자정이 지나면 안 보임)
        todayAvoids.addAll(data.todayAvoidExercises(id));
        model.addAttribute("todayAvoids", todayAvoids);
        return "coach/chat";
    }

    @PostMapping("/send")
    public String send(@RequestParam String message, @RequestParam(required = false) String mode,
                       @RequestParam(required = false) String topic,   // 11/27 홈 [식단/운동 다시 추천 받기]로 들어왔으면 meal / ex
                       HttpSession session, RedirectAttributes ra) {
        if (!message.isBlank() && !record.saveQuestion(loginId(session), message.trim(), topic)) {
            ra.addAttribute("msg", "오늘 질문을 모두 썼어요. 내일 다시 물어봐 주세요");
        }
        return "medication".equals(mode) ? "redirect:/coach/medication" : "redirect:/coach";
    }

    /**
     * 챗봇 답변 아래 [예]/[아니요] 버튼 (chatId = 대화 번호, idx = 그 답변의 몇 번째 확인 항목, decision = YES / NO).
     * 예: 저장하고 다시 추천(10~30초)까지 하면 바로 홈으로 간다. 결과 문장은 대화 기록(chatbot_log.actions)에도 남긴다.
     * 오늘 체성분이 없으면 추천이 실패하는데, 그 이유도 같은 자리에 보인다. mode=medication 이면 약 복용 화면으로 돌아간다.
     */
    @PostMapping("/action")
    public String action(@RequestParam Long chatId, @RequestParam int idx, @RequestParam String decision,
                         @RequestParam(required = false) String mode, HttpSession session, RedirectAttributes ra) {
        String part = actions.decide(loginId(session), chatId, idx, "YES".equals(decision));
        if (part != null) {   // 11/27 추천을 다시 만들었으면 [홈에서 보기]를 또 누르지 않게 바로 홈으로 (바꾼 쪽 탭이 열림)
            ra.addAttribute("msg", CoachingService.PART_EX.equals(part) ? "새 운동으로 바꿨어요" : "새 식단으로 바꿨어요");
            ra.addAttribute("tab", part);
            return "redirect:/home";
        }
        return "medication".equals(mode) ? "redirect:/coach/medication" : "redirect:/coach";
    }

    // ---------- 다시 추천 받기: 홈 → AI 코치(제약 저장) → 이대로 추천 받기 → 홈 ----------

    /** 못 먹는 음식·못 하는 운동 추가 (type=AVOID_FOOD / AVOID_EXERCISE, 쉼표로 여러 개 가능) */
    @PostMapping("/preference/add")
    public String preferenceAdd(@RequestParam String type, @RequestParam String item,
                                HttpSession session, RedirectAttributes ra) {
        String error = record.addPreference(loginId(session), type, item);
        if (error != null) ra.addAttribute("msg", error);
        return "redirect:/coach";
    }

    /** 저장한 제약 하나 삭제 */
    @PostMapping("/preference/remove")
    public String preferenceRemove(@RequestParam String type, @RequestParam String item,
                                   HttpSession session, RedirectAttributes ra) {
        record.removePreference(loginId(session), type, item);
        return "redirect:/coach";
    }

    /**
     * 운동 장소 바꾸기 (place=집/야외/헬스장/모두). 저장 직후 운동 추천만 다시 만들어 홈으로 (10~30초 걸림).
     * from=settings 이면 (설정 화면 코칭 제약에서 눌렀으면) 실패해도 설정 화면으로 돌아간다.
     */
    @PostMapping("/preference/exercise-place")
    public String exercisePlace(@RequestParam String place,
                                @RequestParam(required = false) String from,
                                HttpSession session, RedirectAttributes ra) {
        String id = loginId(session);
        String back = "settings".equals(from) ? "redirect:/settings?edit=cx" : "redirect:/coach";
        String error = record.setExercisePlace(id, place);
        if (error != null) {
            ra.addAttribute("msg", error);
            return back;
        }
        String shown = place.trim();
        try {
            coaching.recommendAndSave(id, CoachingService.PART_EX);   // 운동만 새로 (오늘 추천이 없으면 전체를 새로 만듦)
            ra.addAttribute("msg", "운동 장소를 '" + shown + "'(으)로 바꾸고 운동을 다시 추천했어요");
            ra.addAttribute("tab", CoachingService.PART_EX);          // 홈에서 운동 탭이 열리게
            return "redirect:/home";
        } catch (IllegalStateException | AiServerException e) {      // 예: 오늘 체성분 미입력
            ra.addAttribute("msg", "운동 장소는 '" + shown + "'(으)로 바꿨어요. 다만 추천은 만들지 못했어요: " + e.getMessage());
            return back;
        }
    }

    /** '이대로 추천 받기': 저장된 제약을 반영해 추천을 다시 만들어 저장하고 홈으로 (10~30초 걸림) */
    @PostMapping("/regenerate")
    public String regenerate(@RequestParam(required = false) String topic,   // 11/27 meal(식단만) / ex(운동만) / 없으면 둘 다
                             @RequestParam(required = false) String fresh,   // 1이면 지금 추천을 오늘만 빼고 다시 ([그냥 다른 걸로])
                             HttpSession session, RedirectAttributes ra) {
        String id = loginId(session);
        String part = CoachingService.PART_MEAL.equals(topic) || CoachingService.PART_EX.equals(topic) ? topic : "all";
        boolean one = !"all".equals(part);
        try {
            if (one && "1".equals(fresh)) {
                String err = actions.changeToday(id, part);
                if (err != null) throw new IllegalStateException(err);
            } else {
                coaching.recommendAndSave(id, part);
            }
            ra.addAttribute("msg", !one ? "바뀐 조건으로 오늘의 추천을 다시 만들었어요"
                    : CoachingService.PART_MEAL.equals(part) ? "새 식단으로 바꿨어요" : "새 운동으로 바꿨어요");
            if (one) ra.addAttribute("tab", part);   // 홈에서 바꾼 쪽 탭이 열리게
            return "redirect:/home";
        } catch (IllegalStateException | AiServerException e) {
            ra.addAttribute("msg", e.getMessage());
            if (one) ra.addAttribute("topic", part);
            return "redirect:/coach";
        }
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
