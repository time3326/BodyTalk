package com.smhrd.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 11/25 식단 사진 음식 인식 (팀원 FoodChat.java를 서비스로 옮김)
 *  - recognize: 음식 사진 → OpenAI(gpt-4.1-mini) → 한국어 음식 이름 목록
 *  - gov: 음식 이름 → 식약처 식품영양성분DB(FoodNtrCpntDbInfo03) 후보 (100g 같은 기준량 기준 값)
 * 키는 환경변수로만 받는다: OPENAI_API_KEY, FOOD_API_KEY(공공데이터포털 Decoding 키).
 * application.properties·git에는 넣지 않는다. 키가 없으면 ready()/govReady()가 false → 화면이 '준비 중'으로 보여 줌.
 * 사진은 OpenAI로 보내기만 하고 바디톡 서버·DB에는 저장하지 않는다.
 */
@Service
public class FoodVisionService {

    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final String MODEL = "gpt-4.1-mini";
    private static final String PROMPT = "주 음식, 별도 반찬, 식별 가능한 토핑을 구분해 한국어 음식 이름만 foods 문자열 배열로 반환한다. "
            + "중복 제거. 불확실한 항목은 제외한다. 조리 방법, 중량, 영양 정보, 설명을 제외한다. 식별할 수 없으면 빈 배열. JSON만 출력한다. "
            + "이름은 '쌀밥', '김치찌개', '배추김치'처럼 한국 식당·영양 DB에서 흔히 쓰는 구체적인 이름으로 쓴다. '탕', '찌개', '반찬'처럼 종류만 쓰지 않는다.";

    /**
     * 11/25 AI가 부르는 이름과 음식 DB 이름이 자주 다른 것 (찾을 때만 바꿔 씀, 화면에는 AI 이름도 남김).
     * 음식 목록(food_db)·식약처에 같은 음식이 다른 이름으로 있을 때 여기 한 줄씩 추가.
     */
    private static final Map<String, String> ALIAS = Map.ofEntries(
            Map.entry("밥", "쌀밥"), Map.entry("공기밥", "쌀밥"), Map.entry("흰밥", "쌀밥"), Map.entry("흰쌀밥", "쌀밥"),
            Map.entry("김치", "배추김치"));

    /** 찾을 때 쓸 이름: 띄어쓰기 없앤 뒤 ALIAS에 있으면 바꾼 이름, 없으면 그대로 */
    public static String searchName(String name) {
        String k = name == null ? "" : name.replaceAll("\\s+", "");
        return ALIAS.getOrDefault(k, k);
    }
    private static final String GOV_URL = "https://apis.data.go.kr/1471000/FoodNtrCpntDbInfo03/getFoodNtrCpntDbInq03";

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper om;
    private final String openAiKey;
    private final String foodKey;

    public FoodVisionService(ObjectMapper om,
                             @Value("${OPENAI_API_KEY:}") String openAiKey,
                             @Value("${FOOD_API_KEY:}") String foodKey) {
        this.om = om;
        this.openAiKey = openAiKey == null ? "" : openAiKey.trim();
        this.foodKey = foodKey == null ? "" : foodKey.trim();
    }

    /** 사진 인식을 쓸 수 있는지 (OPENAI_API_KEY 있음) */
    public boolean ready() { return !openAiKey.isEmpty(); }

    /** 식약처 후보 찾기를 쓸 수 있는지 (FOOD_API_KEY 있음) */
    public boolean govReady() { return !foodKey.isEmpty(); }

    /**
     * 사진 속 음식 이름 (중복 없이, 최대 10개).
     * 사진이 잘못됐으면 IllegalArgumentException(화면 문장), 키 없음 IllegalStateException, 외부 API 문제 AiServerException
     */
    public List<String> recognize(MultipartFile file) {
        if (!ready()) throw new IllegalStateException("사진 음식 인식이 아직 준비 중이에요");
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("사진을 골라 주세요");
        String type = file.getContentType();
        if (type == null || !TYPES.contains(type)) throw new IllegalArgumentException("JPG, PNG, WEBP 사진만 올릴 수 있어요");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("사진은 10MB 이하로 올려 주세요");

        try {
            ObjectNode body = om.createObjectNode();
            body.put("model", MODEL);
            body.put("store", false);
            body.putObject("response_format").put("type", "json_object");
            ArrayNode msgs = body.putArray("messages");
            msgs.addObject().put("role", "system").put("content", PROMPT);
            ArrayNode content = msgs.addObject().put("role", "user").putArray("content");
            content.addObject().put("type", "image_url").putObject("image_url")
                    .put("url", "data:" + type + ";base64," + Base64.getEncoder().encodeToString(file.getBytes()));

            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/chat/completions"))
                    .header("Authorization", "Bearer " + openAiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            JsonNode res = om.readTree(send(req, "OpenAI"));
            String text = res.path("choices").path(0).path("message").path("content").asString("");
            JsonNode foods = om.readTree(text.isBlank() ? "{}" : text).path("foods");
            Set<String> out = new LinkedHashSet<>();
            if (foods.isArray()) for (JsonNode n : foods) {
                String s = n.isString() ? n.asString().trim() : "";
                if (!s.isEmpty() && s.length() <= 40) out.add(s);
                if (out.size() >= 10) break;
            }
            return new ArrayList<>(out);
        } catch (AiServerException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new AiServerException("사진 음식 인식 실패", e);
        }
    }

    /**
     * 식약처 식품영양성분DB 후보 최대 5개. 값은 기준량(보통 100g) 기준:
     * name, maker(있으면), baseG(기준량 g), kcal, carb, protein, fat
     */
    public List<Map<String, Object>> gov(String q) {
        if (!govReady()) throw new IllegalStateException("식약처 영양 DB 찾기가 아직 준비 중이에요");
        String name = q == null ? "" : q.strip();
        if (name.isEmpty() || name.length() > 40) throw new IllegalArgumentException("음식 이름을 확인해 주세요");
        // 11/25 바꿔 찾을 이름(공기밥→쌀밥 등)으로 먼저, 없으면 원래 이름으로
        String alt = searchName(name);
        if (!alt.equals(name)) {
            List<Map<String, Object>> r = govOnce(alt);
            if (!r.isEmpty()) return r;
        }
        return govOnce(name);
    }

    private List<Map<String, Object>> govOnce(String name) {
        String url = GOV_URL + "?type=json&pageNo=1&numOfRows=5"
                + "&serviceKey=" + URLEncoder.encode(foodKey, StandardCharsets.UTF_8)
                + "&FOOD_NM_KR=" + URLEncoder.encode(name, StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25)).GET().build();
        try {
            JsonNode body = om.readTree(send(req, "식약처")).path("body");
            JsonNode items = body.path("items");
            if (items.isObject()) items = items.path("item");   // 응답이 {items:{item:[..]}} 모양일 때
            List<Map<String, Object>> out = new ArrayList<>();
            if (items.isArray()) for (JsonNode it : items) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", it.path("FOOD_NM_KR").asString(""));
                String maker = it.path("MAKER_NM").asString("");
                m.put("maker", maker.isBlank() || "해당없음".equals(maker) ? "" : maker);
                m.put("baseG", grams(it.path("NUTRI_AMOUNT_SERV").asString(""), it.path("SERVING_SIZE").asString("")));
                // 식약처 항목 번호 (FoodNtrCpntDbInfo03 명세): AMT_NUM1 에너지 kcal, AMT_NUM3 단백질, AMT_NUM4 지방, AMT_NUM6 탄수화물 (g)
                m.put("kcal", dec(it.path("AMT_NUM1")));
                m.put("protein", dec(it.path("AMT_NUM3")));
                m.put("fat", dec(it.path("AMT_NUM4")));
                m.put("carb", dec(it.path("AMT_NUM6")));
                if (!((String) m.get("name")).isBlank() && m.get("kcal") != null) out.add(m);
            }
            return out;
        } catch (AiServerException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new AiServerException("식약처 응답을 읽지 못했어요", e);
        }
    }

    private String send(HttpRequest req, String who) throws IOException {
        try {
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 200) throw new AiServerException(who + " HTTP " + r.statusCode());   // 키·주소는 메시지에 넣지 않음
            return r.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiServerException(who + " 호출이 중단됐어요", e);
        }
    }

    private static final Pattern NUM = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    /** "100g", "100 g", "1회(200g)" → 숫자 g. 못 읽으면 100 */
    private static BigDecimal grams(String... s) {
        for (String v : s) {
            if (v == null || v.isBlank()) continue;
            Matcher g = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(g|ml|mL)").matcher(v);
            Matcher n = g.find() ? g : NUM.matcher(v);
            if (n == g || n.find()) {
                BigDecimal b = new BigDecimal(n.group(1));
                if (b.signum() > 0) return b.stripTrailingZeros();
            }
        }
        return new BigDecimal(100);
    }

    /** 숫자 칸 → 소수 1자리, 빈값·"-"는 null */
    private static BigDecimal dec(JsonNode n) {
        String s = n == null || n.isMissingNode() || n.isNull() ? "" : n.asString("").replace(",", "").trim();
        if (s.isEmpty() || "-".equals(s)) return null;
        try {
            return new BigDecimal(s).setScale(1, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
