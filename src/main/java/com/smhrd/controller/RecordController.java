package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.BodyCompDto;
import com.smhrd.dto.GoalDto;
import com.smhrd.service.AiServerException;
import com.smhrd.service.BodyOcrService;
import com.smhrd.service.CoachingService;
import com.smhrd.service.DailyService;
import com.smhrd.service.FoodVisionService;
import com.smhrd.service.PageDataService;
import com.smhrd.service.RecordService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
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
    private final CoachingService coaching;
    private final BodyOcrService bodyOcr;
    private final DailyService daily;   // 11/24 식단 탭 하루 권장 칼로리 (데일리 '내 범위'와 같은 계산)
    private final FoodVisionService vision;   // 11/25 식단 사진 음식 인식 (OpenAI) + 식약처 영양 DB

    public RecordController(PageDataService data, RecordService record, CoachingService coaching, BodyOcrService bodyOcr,
                            DailyService daily, FoodVisionService vision) {
        this.data = data;
        this.record = record;
        this.coaching = coaching;
        this.bodyOcr = bodyOcr;
        this.daily = daily;
        this.vision = vision;
    }

    // ---------- 체성분 ----------

    /** S-06 체성분 기록 */
    @GetMapping("/body")
    public String body(HttpSession session, Model model) {
        List<BodyCompDto> history = data.bodyHistory(loginId(session));
        model.addAttribute("history", history);
        // 7일 알림은 불러오기(COPY)가 아닌 가장 최근 직접 측정 기준
        model.addAttribute("lastReal", history.stream().filter(b -> !b.copied()).findFirst().orElse(null));
        return "record/body";
    }

    /**
     * "최근 체성분데이터 불러오기" 버튼용. 가장 최근 측정값을 JSON으로 돌려준다 (측정일은 오늘로 두므로 제외).
     * 기록이 없으면 { "found": false }
     */
    @GetMapping("/body/latest")
    @ResponseBody
    public Map<String, Object> bodyLatest(HttpSession session) {
        List<BodyCompDto> history = data.bodyHistory(loginId(session));
        Map<String, Object> res = new LinkedHashMap<>();
        if (history.isEmpty()) {
            res.put("found", false);
            return res;
        }
        BodyCompDto b = history.get(0);
        res.put("found", true);
        res.put("weight", b.weight);
        res.put("skeletalMuscle", b.skeletalMuscle);
        res.put("bodyFatMass", b.bodyFatMass);
        res.put("bodyFatRate", b.bodyFatRate);
        res.put("bmi", b.bmi);
        res.put("bmr", b.bmr);
        return res;
    }

    /**
     * 체성분 캡처 → 수치 읽기 (body.jsp가 fetch로 부름). 저장은 하지 않고, 화면 입력칸에 채울 값만 JSON으로 돌려준다.
     * 돌려주는 값: weight, skeletalMuscle, bodyFatMass, bmr, bmi(없으면 null → 화면이 키로 계산), inputDate(없으면 null), warnings
     * 실패하면 { "message": "화면에 보여 줄 문장" } + 400(사진 문제) / 502(AI 서버 문제)
     */
    @PostMapping("/body/ocr")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> bodyOcrApi(@RequestParam MultipartFile file, HttpSession session) {
        loginId(session);   // 로그인한 회원만 (다른 메서드와 같은 방식)
        try {
            return ResponseEntity.ok(bodyOcr.read(file));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (AiServerException e) {
            return ResponseEntity.status(502).body(Map.of("message", "사진을 읽지 못했어요. 잠시 뒤 다시 시도하거나 직접 입력해 주세요"));
        }
    }

    /** S-07 체성분 인식 결과 확인·수정 (manual=true면 빈 칸으로 직접 입력) */
    @GetMapping("/body/confirm")
    public String bodyConfirm(@RequestParam(defaultValue = "false") boolean manual,
                              HttpSession session, Model model) {
        model.addAttribute("ocr", manual ? null : data.ocrResult(loginId(session)));
        model.addAttribute("imageUrl", null); // TODO: 올린 캡처 이미지 주소
        return "record/body-confirm";
    }

    /**
     * 체성분 저장 → AI 추천 만들어 저장 → 홈으로.
     * 체성분 저장은 RecordService에서 먼저 끝나서(커밋) 추천이 실패해도 체성분은 남는다.
     * 추천은 10초 정도 걸릴 수 있다.
     */
    @PostMapping("/body/save")
    public String bodySave(@RequestParam Map<String, String> form,
                           @RequestParam(required = false) String copied,   // 최근 값 불러오기 버튼을 눌렀으면 값이 옴
                           @RequestParam(required = false) String source,   // 사진(OCR)으로 채웠으면 "OCR"
                           HttpSession session, RedirectAttributes ra) {
        String id = loginId(session);
        GoalDto goalBefore = data.goal(id);   // 11/16 비만두 단계가 올랐는지 비교하려고 저장 전 단계를 기억
        // 입력 방식: 불러오기 = COPY, 사진으로 채웠으면 OCR(고쳐서 저장해도 OCR), 그 밖 = MANUAL
        String method = copied != null ? "COPY" : "OCR".equals(source) ? "OCR" : "MANUAL";
        String error = record.saveBody(id, form, method);
        if (error != null) {
            ra.addFlashAttribute("error", error);
            ra.addFlashAttribute("form", form);   // 입력했던 값을 칸에 다시 채움 (body.jsp)
            return "redirect:/record/body";
        }
        stageUp(id, goalBefore, ra);
        // 추천은 오늘 날짜로 저장했을 때만 만든다 (지난 날짜 기록은 저장만)
        String d = form.get("inputDate");   // saveBody에서 형식 확인을 마친 값
        boolean savedToday = d == null || d.isBlank() || java.time.LocalDate.parse(d.trim()).equals(java.time.LocalDate.now());
        if (!savedToday) {
            ra.addAttribute("msg", "지난 날짜 체성분을 저장했어요. 오늘의 추천은 오늘 날짜로 저장할 때 만들어져요");
            return "redirect:/home";
        }
        try {
            coaching.recommendAndSave(id);
            ra.addAttribute("msg", copied != null
                    ? "불러온 값으로 저장하고 오늘의 추천을 만들었어요"
                    : "체성분을 저장하고 오늘의 추천을 만들었어요 · 내일도 체성분을 입력하면 새 추천을 만들어요");
        } catch (IllegalStateException | AiServerException e) {
            ra.addAttribute("msg", "체성분은 저장했어요. 추천은 만들지 못했어요: " + e.getMessage());
        }
        return "redirect:/home";
    }

    /**
     * 11/16 비만두: 체성분 저장 뒤 단계가 올라갔으면 홈에서 축하 팝업을 한 번 띄운다 (flash "stageUp").
     * 같은 목표 안에서 단계 숫자가 커졌을 때만. 목표가 없으면 띄우지 않는다.
     */
    private void stageUp(String id, GoalDto before, RedirectAttributes ra) {
        if (before == null || before.fixedStage()) return;
        GoalDto after = data.goal(id);
        if (after == null || !before.charTrack().equals(after.charTrack())) return;
        int from = before.charStage(), to = after.charStage();
        if (to <= from) return;
        Map<String, Object> up = new java.util.HashMap<>();
        up.put("track", after.charTrack());
        up.put("trackName", after.charTrackName());
        up.put("from", from);
        up.put("to", to);
        up.put("say", after.charSay(to));
        up.put("percent", after.charPercent());
        ra.addFlashAttribute("stageUp", up);
    }

    // ---------- 식단 ----------

    /** S-10 하루 식단 요약 */
    @GetMapping("/meal")
    public String meal(HttpSession session, Model model) {
        String id = loginId(session);
        model.addAttribute("meals", data.mealsToday(id));
        model.addAttribute("kr", id == null ? null : daily.range(id));   // 11/24 kcalLow ~ kcalHigh
        model.addAttribute("aiReady", vision.ready());     // 11/25 키(OPENAI_API_KEY)가 없으면 사진은 미리보기만
        model.addAttribute("govReady", vision.govReady()); // 11/25 키(FOOD_API_KEY)가 없으면 식약처 후보 없이 검색칸으로
        return "record/meal";
    }

    /**
     * 11/25 사진 속 음식 인식 (meal.jsp가 fetch로 부름). 저장은 하지 않는다.
     * 돌려주는 값: { foods: [ { name: AI가 찾은 이름, match: food_db 1인분 값(검색과 같은 모양) 또는 null } ] }
     * 실패하면 { message } + 400(사진 문제) / 503(키 없음) / 502(OpenAI 문제)
     */
    @PostMapping("/meal/recognize")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> mealRecognize(@RequestParam MultipartFile file, HttpSession session) {
        loginId(session);
        try {
            List<Map<String, Object>> out = new java.util.ArrayList<>();
            for (String name : vision.recognize(file)) {
                // 11/25 이름이 똑같을 때만 음식 목록과 연결 (띄어쓰기 무시, 공기밥→쌀밥 같은 바꿔 찾기 포함).
                // '포함'으로 고르면 김치→김치국, 탕→탕수육처럼 엉뚱한 음식이 들어가서, 똑같은 게 없으면 식약처 후보로 보냄
                Map<String, Object> match = null;
                for (String key : new java.util.LinkedHashSet<>(List.of(name.replaceAll("\\s+", ""), FoodVisionService.searchName(name)))) {
                    match = record.searchFoods(key).stream()
                            .filter(h -> key.equals(String.valueOf(h.get("name")).replaceAll("\\s+", "")))
                            .findFirst().orElse(null);
                    if (match != null) break;   // 원래 이름이 똑같으면 그것, 아니면 바꿔 찾은 이름(공기밥→쌀밥)
                }
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("name", name);
                f.put("match", match);
                out.add(f);
            }
            return ResponseEntity.ok(Map.of("foods", out));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(503).body(Map.of("message", e.getMessage()));
        } catch (AiServerException e) {
            return ResponseEntity.status(502).body(Map.of("message", "사진 속 음식을 찾지 못했어요. 잠시 뒤 다시 시도하거나 오른쪽에서 검색해 주세요"));
        }
    }

    /** 11/25 식약처 식품영양성분DB 후보 (기준량, 보통 100g 기준). food_db에 없는 음식용 */
    @GetMapping("/meal/gov")
    @ResponseBody
    public ResponseEntity<Object> mealGov(@RequestParam(defaultValue = "") String q, HttpSession session) {
        loginId(session);
        try {
            return ResponseEntity.ok(vision.gov(q));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(503).body(Map.of("message", e.getMessage()));
        } catch (AiServerException e) {
            return ResponseEntity.status(502).body(Map.of("message", "식약처 영양 DB에서 찾지 못했어요. 잠시 뒤 다시 시도해 주세요"));
        }
    }

    /** S-08 식단 사진 올리기: 11/19 식단 탭(/record/meal)으로 합침. 예전 링크는 식단 탭으로 보냄 */
    @GetMapping("/meal/upload")
    public String mealUpload() {
        return "redirect:/record/meal";
    }

    /** 음식 이름 검색 (식단 사진 올리기 화면의 검색칸). 1인분 기준 칼로리·탄단지를 JSON으로 */
    @GetMapping("/meal/foods")
    @ResponseBody
    public List<Map<String, Object>> mealFoods(@RequestParam(defaultValue = "") String q) {
        return record.searchFoods(q);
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
        var body = data.bodyHistory(loginId(session)); // 11/20 담은 운동 kcal 미리보기용 최근 체중 (없으면 60kg, 저장 계산과 같음)
        model.addAttribute("exWeight", body.isEmpty() || body.get(0).weight == null ? 60 : body.get(0).weight);
        return "record/exercise";
    }

    @PostMapping("/exercise/save")
    public String exerciseSave(@RequestParam(required = false) List<Long> exerciseId,
                               @RequestParam Map<String, String> form,
                               HttpSession session, RedirectAttributes ra) {
        int n = record.saveExercises(loginId(session), exerciseId, form);
        ra.addAttribute("msg", n > 0 ? "운동 " + n + "개를 저장했어요" : "저장할 운동을 골라 주세요");
        return "redirect:/record/exercise";   // 11/20 저장 후 홈으로 가지 않고 운동 탭에 남음
    }

    /** 오늘 한 운동 삭제 (본인 기록만) */
    @PostMapping("/exercise/delete")
    public String exerciseDelete(@RequestParam Long logId, HttpSession session, RedirectAttributes ra) {
        boolean ok = record.deleteExercise(loginId(session), logId);
        ra.addAttribute("msg", ok ? "운동 기록을 삭제했어요" : "삭제할 기록을 찾지 못했어요");
        return "redirect:/record/exercise";
    }
}
