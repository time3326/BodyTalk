package com.bodytalk.controller;

import com.bodytalk.dto.*;
import com.bodytalk.service.PageDataService;
import com.bodytalk.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 화면(페이지) 컨트롤러 - 프론트엔드 담당.
 * 화면 경로는 목업(bodytalk-web-1106.html)의 data-path와 같다.
 *
 * 화면에 보이는 값은 전부 PageDataService(= DB)에서 받는다. 화면에 직접 적은 숫자는 없다.
 * DB 연결 전에는 PageDataService가 빈 값을 주므로 화면은 "기록이 없어요" 상태로 보인다.
 *
 * 읽기는 PageDataService, 저장(POST)은 RecordService를 부른다.
 * 두 서비스의 DB 코드(엔티티·리포지토리)는 백엔드(팀장님)가 만든다. 지금은 빈 값을 돌려주는 자리만 있다.
 * 로그인하지 않으면 LoginCheck가 /login으로 보낸다.
 */
@Controller
public class PageController {

    private final PageDataService data;
    private final RecordService record;

    public PageController(PageDataService data, RecordService record) {
        this.data = data;
        this.record = record;
    }

    /** 로그인한 회원 아이디 (없으면 null) */
    private String loginId(HttpSession session) {
        Object id = session.getAttribute(GlobalModel.LOGIN_ID);
        return id == null ? null : id.toString();
    }

    private static final String PENDING_GOAL = "pendingGoal";

    private boolean isAdmin(HttpSession session) {
        MemberDto m = data.member(loginId(session));
        return m != null && m.isAdmin();
    }

    private static <T> T first(List<T> list) { return list.isEmpty() ? null : list.get(0); }

    // ---------- 소개 · 로그인 · 가입 ----------

    @GetMapping("/")
    public String index() { return "index"; }

    /** S-01 로그인 */
    @GetMapping("/login")
    public String login() { return "auth/login"; }

    @PostMapping("/login")
    public String loginSubmit(@RequestParam String memberId, @RequestParam String password,
                              HttpSession session, RedirectAttributes ra) {
        MemberDto m = record.login(memberId, password);
        if (m == null) {
            ra.addFlashAttribute("error", "아이디 또는 비밀번호가 맞지 않아요");
            return "redirect:/login";
        }
        session.setAttribute(GlobalModel.LOGIN_ID, m.memberId);
        return m.isAdmin() ? "redirect:/admin/inquiries" : "redirect:/home";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    /** S-02 회원가입 */
    @GetMapping("/signup")
    public String signup() { return "auth/signup"; }

    @PostMapping("/signup")
    public String signupSubmit(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String error = record.signup(form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            return "redirect:/signup";
        }
        session.setAttribute(GlobalModel.LOGIN_ID, form.get("memberId"));
        return "redirect:/onboarding/health";
    }

    /** S-20 건강 정보 (선택) */
    @GetMapping("/onboarding/health")
    public String health() { return "onboarding/health"; }

    @PostMapping("/onboarding/health")
    public String healthSubmit(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String error = record.saveHealth(loginId(session), form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            return "redirect:/onboarding/health";
        }
        return "redirect:/onboarding/goal";
    }

    /** S-03 목표 설정 1/2 */
    @GetMapping("/onboarding/goal")
    public String goal(HttpSession session, Model model) {
        model.addAttribute("goal", data.goal(loginId(session)));
        return "onboarding/goal";
    }

    @PostMapping("/onboarding/goal")
    public String goalSubmit(@RequestParam Map<String, String> form, HttpSession session) {
        // member_goal.start_weight는 필수인데, 가입 직후엔 체성분 기록이 없다.
        // 그래서 기록이 없으면 세션에 두었다가 첫 체성분을 저장할 때 같이 저장한다.
        if (!record.saveGoal(loginId(session), form)) session.setAttribute(PENDING_GOAL, new HashMap<>(form));
        return "redirect:/onboarding/routine";
    }

    /** S-04 목표 설정 2/2 */
    @GetMapping("/onboarding/routine")
    public String routine(HttpSession session, Model model) {
        model.addAttribute("profile", data.profile(loginId(session)));
        return "onboarding/routine";
    }

    @PostMapping("/onboarding/routine")
    public String routineSubmit(@RequestParam Map<String, String> form, HttpSession session) {
        record.saveProfile(loginId(session), form);
        return "redirect:/record/body";
    }

    // ---------- 홈 ----------

    /** S-05 홈 */
    @GetMapping("/home")
    public String home(HttpSession session, Model model) {
        model.addAttribute("h", data.home(loginId(session)));
        return "home";
    }

    @GetMapping("/dashboard")
    public String dashboard() { return "redirect:/home"; }

    // ---------- 기록 ----------

    /** S-06 체성분 기록 */
    @GetMapping("/record/body")
    public String recordBody(HttpSession session, Model model) {
        model.addAttribute("history", data.bodyHistory(loginId(session)));
        return "record/body";
    }

    @PostMapping("/record/body/upload")
    public String recordBodyUpload(@RequestParam MultipartFile file) {
        // TODO: 캡처를 FastAPI OCR로 보내고, 결과를 ocrResult()에서 꺼낼 수 있게 저장
        return "redirect:/record/body/confirm";
    }

    /** S-07 체성분 인식 결과 확인·수정 (manual=true면 빈 칸으로 직접 입력) */
    @GetMapping("/record/body/confirm")
    public String recordBodyConfirm(@RequestParam(defaultValue = "false") boolean manual,
                                    HttpSession session, Model model) {
        model.addAttribute("ocr", manual ? null : data.ocrResult(loginId(session)));
        model.addAttribute("imageUrl", null); // TODO: 올린 캡처 이미지 주소
        return "record/body-confirm";
    }

    @PostMapping("/record/body/save")
    public String recordBodySave(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String id = loginId(session);
        boolean firstTime = data.bodyHistory(id).isEmpty();
        String error = record.saveBody(id, form, "MANUAL"); // TODO(AI): OCR 결과를 고친 값이면 OCR
        if (error != null) {
            ra.addAttribute("manual", true);
            ra.addFlashAttribute("error", error);
            return "redirect:/record/body/confirm";
        }
        @SuppressWarnings("unchecked")
        Map<String, String> pending = (Map<String, String>) session.getAttribute(PENDING_GOAL);
        if (pending != null && record.saveGoal(id, pending)) session.removeAttribute(PENDING_GOAL);
        ra.addAttribute("msg", "체성분을 저장했어요 · 다음 측정은 7일 뒤");
        return firstTime ? "redirect:/coach/start" : "redirect:/home";
    }

    /** S-10 하루 식단 요약 */
    @GetMapping("/record/meal")
    public String recordMeal(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("meals", data.mealsToday(id));
        model.addAttribute("nutrition", data.nutritionToday(id));
        return "record/meal";
    }

    /** S-08 식단 사진 올리기 */
    @GetMapping("/record/meal/upload")
    public String recordMealUpload(HttpSession session, Model model) {
        model.addAttribute("meals", data.mealsToday(loginId(session)));
        return "record/meal-upload";
    }

    @PostMapping("/record/meal/upload")
    public String recordMealUploadSubmit(@RequestParam MultipartFile file) {
        // TODO: 사진을 FastAPI(Qwen3-VL)로 보내고, 결과를 foodAnalysis()에서 꺼낼 수 있게 저장
        return "redirect:/record/meal/confirm";
    }

    /** S-09 음식 분석 결과 확인·수정 */
    @GetMapping("/record/meal/confirm")
    public String recordMealConfirm(HttpSession session, Model model) {
        model.addAttribute("foods", data.foodAnalysis(loginId(session)));
        model.addAttribute("imageUrl", null); // TODO: 올린 음식 사진 주소
        return "record/meal-confirm";
    }

    @PostMapping("/record/meal/save")
    public String recordMealSave(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        boolean saved = record.saveMeal(loginId(session), form);
        ra.addAttribute("msg", saved ? "식단을 저장했어요" : "저장할 음식이 없어요");
        return "redirect:/record/meal";
    }

    /** S-11 운동 기록 */
    @GetMapping("/record/exercise")
    public String recordExercise(HttpSession session, Model model) {
        model.addAttribute("catalog", data.exerciseCatalog());
        model.addAttribute("todayEx", data.exercisesToday(loginId(session)));
        return "record/exercise";
    }

    @PostMapping("/record/exercise/save")
    public String recordExerciseSave(@RequestParam(required = false) List<Long> exerciseId,
                                     HttpSession session, RedirectAttributes ra) {
        int n = record.saveExercises(loginId(session), exerciseId);
        ra.addAttribute("msg", n > 0 ? "운동을 저장했어요" : "저장할 운동을 골라 주세요");
        return n > 0 ? "redirect:/home" : "redirect:/record/exercise";
    }

    // ---------- 코칭 ----------

    private void addBodyAndGoal(String id, Model model) {
        model.addAttribute("last", first(data.bodyHistory(id)));
        model.addAttribute("goal", data.goal(id));
    }

    /** S-16 코칭 시작 */
    @GetMapping("/coach/start")
    public String coachStart(HttpSession session, Model model) {
        addBodyAndGoal(loginId(session), model);
        return "coach/start";
    }

    /** S-17 평소 식단·운동 입력 */
    @GetMapping("/coach/start/routine")
    public String coachStartRoutine(HttpSession session, Model model) {
        List<CoachItemDto> routine = data.routine(loginId(session));
        Map<String, CoachItemDto> meals = new HashMap<>();
        routine.stream().filter(r -> "식단".equals(r.group)).forEach(r -> meals.put(r.tag, r));
        Set<String> ex = routine.stream().filter(r -> "운동".equals(r.group)).map(r -> r.content).collect(Collectors.toSet());
        model.addAttribute("routineMeals", meals);
        model.addAttribute("routineEx", ex);
        model.addAttribute("catalog", data.exerciseCatalog());
        return "coach/start-routine";
    }

    @PostMapping("/coach/start/routine")
    public String coachStartRoutineSubmit(@RequestParam(required = false) List<Long> exerciseId, HttpSession session) {
        record.saveRoutineExercises(loginId(session), exerciseId);
        // TODO(AI): FastAPI로 보완 추천 요청 → 결과를 coach_item(kind=SUGGEST)에 저장
        return "redirect:/coach/start/suggest";
    }

    /** S-18 보완 추천 */
    @GetMapping("/coach/start/suggest")
    public String coachStartSuggest(HttpSession session, Model model) {
        String id = loginId(session);
        addBodyAndGoal(id, model);
        List<CoachItemDto> s = data.suggestions(id);
        model.addAttribute("suggestMeal", s.stream().filter(i -> "식단".equals(i.group)).toList());
        model.addAttribute("suggestEx", s.stream().filter(i -> "운동".equals(i.group)).toList());
        return "coach/start-suggest";
    }

    /** S-19 기본 추천 */
    @GetMapping("/coach/start/basic")
    public String coachStartBasic(HttpSession session, Model model) {
        String id = loginId(session);
        addBodyAndGoal(id, model);
        List<CoachItemDto> s = data.basicPlan(id);
        model.addAttribute("basicMeal", s.stream().filter(i -> "식단".equals(i.group)).toList());
        model.addAttribute("basicEx", s.stream().filter(i -> "운동".equals(i.group)).toList());
        return "coach/start-basic";
    }

    /** S-12 AI 코치 */
    @GetMapping("/coach")
    public String coach(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("chats", data.chatToday(id));
        model.addAttribute("plan", data.todayPlan(id));
        model.addAttribute("memory", data.coachMemory(id));
        return "coach/chat";
    }

    @PostMapping("/coach/send")
    public String coachSend(@RequestParam String message, @RequestParam(required = false) String mode,
                            HttpSession session, RedirectAttributes ra) {
        if (!message.isBlank() && !record.saveQuestion(loginId(session), message.trim())) {
            ra.addAttribute("msg", "오늘 질문을 모두 썼어요. 내일 다시 물어봐 주세요");
        }
        return "medication".equals(mode) ? "redirect:/coach/medication" : "redirect:/coach";
    }

    /** S-21 약 복용 중 AI 코칭 */
    @GetMapping("/coach/medication")
    public String coachMedication(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("chats", data.chatToday(id));
        model.addAttribute("refs", data.medicationRefs(id));
        model.addAttribute("h", data.home(id));
        return "coach/medication";
    }

    // ---------- 리포트 · 내 정보 ----------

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
        return "settings";
    }

    /** S-15 무료·유료 안내 */
    @GetMapping("/plan")
    public String plan() { return "plan"; }

    // ---------- 고객센터 ----------

    /** S-23 문의 목록 */
    @GetMapping("/support")
    public String support(HttpSession session, Model model) {
        model.addAttribute("inquiries", data.myInquiries(loginId(session)));
        return "support/list";
    }

    /** S-24 문의 작성 */
    @GetMapping("/support/new")
    public String supportNew() { return "support/new"; }

    @PostMapping("/support/new")
    public String supportNewSubmit(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String error = record.saveInquiry(loginId(session), form);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            return "redirect:/support/new";
        }
        ra.addAttribute("msg", "문의가 접수됐어요");
        return "redirect:/support";
    }

    /** S-25 문의 상세 */
    @GetMapping("/support/detail")
    public String supportDetail(@RequestParam Long id, HttpSession session, Model model) {
        InquiryDto q = data.inquiry(id);
        if (q != null && !q.memberId.equals(loginId(session)) && !isAdmin(session)) q = null; // 남의 문의는 안 보임
        model.addAttribute("q", q);
        return "support/detail";
    }

    // ---------- 관리자 ----------

    /** S-26 관리자 문의 관리. id를 주면 오른쪽에 그 문의를 연다 */
    @GetMapping("/admin/inquiries")
    public String adminInquiries(@RequestParam(required = false) Long id, HttpSession session, Model model) {
        if (!isAdmin(session)) return "redirect:/home";
        List<InquiryDto> all = data.allInquiries();
        InquiryDto sel = id != null ? data.inquiry(id)
                : all.stream().filter(q -> !q.done()).findFirst().orElse(null);
        model.addAttribute("inquiries", all);
        model.addAttribute("sel", sel);
        return "admin/inquiries";
    }

    @PostMapping("/admin/inquiries/answer")
    public String adminAnswer(@RequestParam Long id, @RequestParam String answer,
                              HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) return "redirect:/home";
        record.answerInquiry(id, answer, loginId(session));
        ra.addAttribute("id", id);
        ra.addAttribute("msg", "답변을 등록했어요");
        return "redirect:/admin/inquiries";
    }
}
