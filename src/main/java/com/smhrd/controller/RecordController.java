package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * 기록: 체성분 · 식단 · 운동
 * 화면: views/record/*.jsp
 */
@Controller
@RequestMapping("/record")
public class RecordController {

    private final PageDataService data;
    private final RecordService record;

    public RecordController(PageDataService data, RecordService record) {
        this.data = data;
        this.record = record;
    }

    // ---------- 체성분 ----------

    /** S-06 체성분 기록 */
    @GetMapping("/body")
    public String body(HttpSession session, Model model) {
        model.addAttribute("history", data.bodyHistory(loginId(session)));
        return "record/body";
    }

    @PostMapping("/body/upload")
    public String bodyUpload(@RequestParam MultipartFile file) {
        // TODO: 캡처를 FastAPI OCR로 보내고, 결과를 ocrResult()에서 꺼낼 수 있게 저장
        return "redirect:/record/body/confirm";
    }

    /** S-07 체성분 인식 결과 확인·수정 (manual=true면 빈 칸으로 직접 입력) */
    @GetMapping("/body/confirm")
    public String bodyConfirm(@RequestParam(defaultValue = "false") boolean manual,
                              HttpSession session, Model model) {
        model.addAttribute("ocr", manual ? null : data.ocrResult(loginId(session)));
        model.addAttribute("imageUrl", null); // TODO: 올린 캡처 이미지 주소
        return "record/body-confirm";
    }

    @PostMapping("/body/save")
    public String bodySave(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        String id = loginId(session);
        boolean firstTime = data.bodyHistory(id).isEmpty();
        String error = record.saveBody(id, form, "MANUAL"); // TODO(AI): OCR 결과를 고친 값이면 OCR
        if (error != null) {
            ra.addAttribute("manual", true);
            ra.addFlashAttribute("error", error);
            return "redirect:/record/body/confirm";
        }
        // 온보딩(OnboardingController)에서 보관해 둔 목표가 있으면 지금 같이 저장
        @SuppressWarnings("unchecked")
        Map<String, String> pending = (Map<String, String>) session.getAttribute(SessionKeys.PENDING_GOAL);
        if (pending != null && record.saveGoal(id, pending)) session.removeAttribute(SessionKeys.PENDING_GOAL);
        ra.addAttribute("msg", "체성분을 저장했어요 · 다음 측정은 7일 뒤");
        return firstTime ? "redirect:/coach/start" : "redirect:/home";
    }

    // ---------- 식단 ----------

    /** S-10 하루 식단 요약 */
    @GetMapping("/meal")
    public String meal(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("meals", data.mealsToday(id));
        model.addAttribute("nutrition", data.nutritionToday(id));
        return "record/meal";
    }

    /** S-08 식단 사진 올리기 */
    @GetMapping("/meal/upload")
    public String mealUpload(HttpSession session, Model model) {
        model.addAttribute("meals", data.mealsToday(loginId(session)));
        return "record/meal-upload";
    }

    @PostMapping("/meal/upload")
    public String mealUploadSubmit(@RequestParam MultipartFile file) {
        // TODO: 사진을 FastAPI(Qwen3-VL)로 보내고, 결과를 foodAnalysis()에서 꺼낼 수 있게 저장
        return "redirect:/record/meal/confirm";
    }

    /** S-09 음식 분석 결과 확인·수정 */
    @GetMapping("/meal/confirm")
    public String mealConfirm(HttpSession session, Model model) {
        model.addAttribute("foods", data.foodAnalysis(loginId(session)));
        model.addAttribute("imageUrl", null); // TODO: 올린 음식 사진 주소
        return "record/meal-confirm";
    }

    @PostMapping("/meal/save")
    public String mealSave(@RequestParam Map<String, String> form, HttpSession session, RedirectAttributes ra) {
        boolean saved = record.saveMeal(loginId(session), form);
        ra.addAttribute("msg", saved ? "식단을 저장했어요" : "저장할 음식이 없어요");
        return "redirect:/record/meal";
    }

    // ---------- 운동 ----------

    /** S-11 운동 기록 */
    @GetMapping("/exercise")
    public String exercise(HttpSession session, Model model) {
        model.addAttribute("catalog", data.exerciseCatalog());
        model.addAttribute("todayEx", data.exercisesToday(loginId(session)));
        return "record/exercise";
    }

    @PostMapping("/exercise/save")
    public String exerciseSave(@RequestParam(required = false) List<Long> exerciseId,
                               HttpSession session, RedirectAttributes ra) {
        int n = record.saveExercises(loginId(session), exerciseId);
        ra.addAttribute("msg", n > 0 ? "운동을 저장했어요" : "저장할 운동을 골라 주세요");
        return n > 0 ? "redirect:/home" : "redirect:/record/exercise";
    }
}
